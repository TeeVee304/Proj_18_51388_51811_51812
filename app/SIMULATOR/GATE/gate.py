import os
import json
import time
import hmac
import base64
import hashlib
import logging
import threading
from functools import wraps
from datetime import datetime, timezone
from flask import Flask, request, jsonify

app = Flask(__name__)
logging.basicConfig(level=logging.INFO, format='%(asctime)s - %(levelname)s - %(message)s')

# ---------------------------------------------------------------------------
# CONFIGURAÇÃO
# ---------------------------------------------------------------------------
CACHE_FILE_PATH = os.environ.get('CACHE_FILE_PATH', '/app/data/gate_cache.json')
CACHE_TTL_HOURS = int(os.environ.get('CACHE_TTL_HOURS', 8))   # 1 turno = 8h

# Dashboard de teste (camada de apresentação). Ativo por defeito.
# Em produção defina GATE_UI_ENABLED=0 para remover o dashboard e os
# endpoints auxiliares /api/ui/*, deixando apenas a API protegida por HMAC.
GATE_UI_ENABLED = os.environ.get('GATE_UI_ENABLED', '1') == '1'

# ---------------------------------------------------------------------------
# SEGURANÇA — Autenticação HMAC-SHA256
# Mesmo esquema usado pelo Cabinet e validado pelo Backend:
#   assinatura = base64( HMAC_SHA256(secret, timestamp + nonce + body) )
# Headers esperados: X-STC-Signature, X-STC-Timestamp, X-STC-Nonce
# ---------------------------------------------------------------------------
HMAC_SECRET = os.environ.get(
    'HMAC_SECRET',
    '4B6C9D2E1F3A5B7C9D0E2F4A6B8C0D1E3F5A7B9C1D3E5F7A9B1C3D5E7F9A1C3E'
)
# Rejeitar pedidos cujo timestamp se afaste mais do que esta janela (anti-replay)
HMAC_MAX_SKEW_MS = int(os.environ.get('HMAC_MAX_SKEW_MS', 5 * 60 * 1000))   # 5 min


def require_hmac(f):
    """
    Decorator que valida a assinatura HMAC-SHA256 de um pedido recebido.
    Aplica-se aos endpoints sensíveis (webhook do Backend e scan da cancela)
    para impedir que terceiros injetem dados ou disparem aberturas.
    """
    @wraps(f)
    def wrapper(*args, **kwargs):
        sig   = request.headers.get('X-STC-Signature', '')
        ts    = request.headers.get('X-STC-Timestamp', '')
        nonce = request.headers.get('X-STC-Nonce', '')
        body  = request.get_data(as_text=True)

        if not (sig and ts and nonce):
            logging.warning("HMAC rejected: missing authentication headers.")
            return jsonify({"error": "Missing HMAC authentication headers."}), 401

        # 1. Frescura — protege contra reenvio de pedidos antigos (replay)
        try:
            skew = abs(int(time.time() * 1000) - int(ts))
        except ValueError:
            logging.warning("HMAC rejected: malformed timestamp.")
            return jsonify({"error": "Malformed timestamp."}), 401
        if skew > HMAC_MAX_SKEW_MS:
            logging.warning(f"HMAC rejected: stale timestamp (skew {skew} ms).")
            return jsonify({"error": "Stale timestamp."}), 401

        # 2. Recalcular e comparar em tempo constante
        expected = base64.b64encode(
            hmac.new(
                HMAC_SECRET.encode('utf-8'),
                f"{ts}{nonce}{body}".encode('utf-8'),
                hashlib.sha256
            ).digest()
        ).decode('utf-8')

        if not hmac.compare_digest(sig, expected):
            logging.warning("HMAC rejected: invalid signature.")
            return jsonify({"error": "Invalid signature."}), 401

        return f(*args, **kwargs)
    return wrapper

# ---------------------------------------------------------------------------
# READ MODEL RAM
# Mapa principal em memória: technician_id -> pending_tools_count
# ---------------------------------------------------------------------------
read_model: dict[str, int] = {}

# Metadados do modo de operação
network_mode = {
    "online": True,
    "last_sync": None,           # Timestamp da última atualização recebida do Backend
    "cache_loaded_at": None,     # Timestamp em que o cache foi carregado do disco
}

# ---------------------------------------------------------------------------
# PERSISTÊNCIA EM DISCO — Cache Offline
# ---------------------------------------------------------------------------

def _ensure_cache_dir():
    """Garante que a pasta de cache existe."""
    os.makedirs(os.path.dirname(CACHE_FILE_PATH), exist_ok=True)


def persist_cache():
    """
    Persiste o Read Model atual em disco (JSON) com metadados de sincronização.
    Chamado sempre que o Read Model é atualizado via webhook do Backend.
    """
    try:
        _ensure_cache_dir()
        payload = {
            "persisted_at": datetime.now(timezone.utc).isoformat(),
            "cache_ttl_hours": CACHE_TTL_HOURS,
            "read_model": read_model
        }
        with open(CACHE_FILE_PATH, 'w', encoding='utf-8') as f:
            json.dump(payload, f, indent=2, ensure_ascii=False)
        logging.info(f"Cache persisted to disk: {CACHE_FILE_PATH} ({len(read_model)} entries)")
    except Exception as e:
        logging.error(f"Failed to persist cache to disk: {e}")


def load_cache_from_disk() -> bool:
    """
    Tenta carregar o Read Model a partir do cache em disco.
    Retorna True se o cache foi carregado com sucesso e não expirou.
    Retorna False se o cache não existe ou expirou (sistema deve bloquear tudo).
    """
    global read_model, network_mode

    if not os.path.exists(CACHE_FILE_PATH):
        logging.warning("No cache found on disk. Read Model started empty.")
        return False

    try:
        with open(CACHE_FILE_PATH, 'r', encoding='utf-8') as f:
            payload = json.load(f)

        persisted_at = datetime.fromisoformat(payload["persisted_at"])
        age_hours = (datetime.now(timezone.utc) - persisted_at).total_seconds() / 3600

        if age_hours > CACHE_TTL_HOURS:
            logging.critical(
                f"Cache expired! It was {age_hours:.1f}h old (maximum: {CACHE_TTL_HOURS}h). "
                f"Operating in FAIL-SECURE mode — all exits blocked."
            )
            # Apagar cache expirado para não reutilizar acidentalmente
            os.remove(CACHE_FILE_PATH)
            return False

        read_model = payload.get("read_model", {})
        network_mode["cache_loaded_at"] = persisted_at.isoformat()
        network_mode["last_sync"] = persisted_at.isoformat()
        logging.warning(
            f"OFFLINE MODE — Cache loaded from disk (age: {age_hours:.1f}h). "
            f"{len(read_model)} technicians in memory."
        )
        return True

    except Exception as e:
        logging.error(f"Error reading cache from disk: {e}")
        return False


# Estado de operação: cache válido?
cache_is_valid = load_cache_from_disk()
if not cache_is_valid and not read_model:
    logging.warning("System without valid cache. In Fail-Secure until first synchronization with the Backend.")


# ---------------------------------------------------------------------------
# LÓGICA PARTILHADA
# Funções internas reutilizadas tanto pela API protegida por HMAC como
# pelos endpoints auxiliares do dashboard (/api/ui/*).
# ---------------------------------------------------------------------------

def _apply_tools_update(technician_id: str, pending_tools: int):
    """Atualiza o Read Model RAM e persiste o snapshot em disco."""
    global cache_is_valid
    read_model[technician_id] = pending_tools
    network_mode["last_sync"] = datetime.now(timezone.utc).isoformat()
    network_mode["online"] = True
    cache_is_valid = True
    logging.info(f"Read Model Updated -> Technician: {technician_id} | Pending: {pending_tools}")
    persist_cache()


def _current_mode_label() -> str:
    """Determina o modo de operação atual para incluir nas respostas."""
    is_online = network_mode["online"] and network_mode.get("cache_loaded_at") is None
    return "ONLINE" if is_online else "OFFLINE_CACHE"


def _evaluate_scan(technician_id: str):
    """
    Lógica de decisão de uma leitura RFID.
    Devolve (payload_dict, http_status). Partilhada pelo endpoint físico
    (/api/gate/scan, protegido por HMAC) e pelo dashboard (/api/ui/scan).
    """
    # ── MODO FAIL-SECURE: cache expirado e sem sincronização recente ──────────
    if not cache_is_valid and not read_model:
        logging.critical(
            f"RFID Scan [{technician_id}] -> FAIL-SECURE ACTIVE. "
            "No valid data. Exit BLOCKED by security protocol."
        )
        return ({
            "technician_id": technician_id,
            "authorized": False,
            "mode": "FAIL_SECURE",
            "message": "System in maximum security mode (network unavailable and cache expired). "
                       "Contact the Shift Supervisor.",
            "pending_tools": None
        }, 503)

    # ── MODO NORMAL (online) ou OFFLINE COM CACHE VÁLIDO ─────────────────────
    pending_tools = read_model.get(technician_id, 0)
    authorized = (pending_tools == 0)
    mode_label = _current_mode_label()

    if authorized:
        logging.info(
            f"RFID Scan [{technician_id}] -> ACCESS AUTHORIZED "
            f"(mode: {mode_label}, 0 pending tools)"
        )
        return ({
            "technician_id": technician_id,
            "authorized": True,
            "mode": mode_label,
            "message": "Exit Authorized. Gate Open.",
            "pending_tools": 0
        }, 200)

    logging.warning(
        f"RFID Scan [{technician_id}] -> ACCESS BLOCKED "
        f"(mode: {mode_label}, {pending_tools} pending tool(s))"
    )
    return ({
        "technician_id": technician_id,
        "authorized": False,
        "mode": mode_label,
        "message": "Exit Blocked. Return tools before exiting.",
        "pending_tools": pending_tools
    }, 403)


# ---------------------------------------------------------------------------
# ENDPOINTS — API (protegida por HMAC)
# ---------------------------------------------------------------------------

@app.route('/api/webhook/tools_updated', methods=['POST'])
@require_hmac
def tools_updated():
    """
    Webhook chamado assincronamente pelo Backend sempre que
    há uma alteração no número de ferramentas pendentes de um técnico.
    Atualiza o Read Model RAM e persiste o snapshot em disco.
    """
    data = request.json
    if not data or 'technician_id' not in data or 'pending_tools' not in data:
        return jsonify({"error": "Invalid payload. Required 'technician_id' and 'pending_tools'."}), 400

    technician_id = str(data['technician_id'])
    pending_tools = int(data['pending_tools'])
    _apply_tools_update(technician_id, pending_tools)

    return jsonify({
        "message": "Read model updated successfully.",
        "state": read_model[technician_id],
        "persisted": True
    }), 200


@app.route('/api/gate/scan', methods=['POST'])
@require_hmac
def scan_rfid():
    """
    Simula a leitura de um cartão RFID pela cancela física.

    Modos de Operação:
    - ONLINE:        Consulta RAM em tempo real (latência ultra-baixa).
    - OFFLINE/CACHE: Opera com o último snapshot válido do disco (até CACHE_TTL_HOURS).
    - FAIL-SECURE:   Se o cache expirou, bloqueia TODAS as saídas e emite alerta.
    """
    data = request.json
    if not data or 'technician_id' not in data:
        return jsonify({"error": "Invalid payload. Required 'technician_id'."}), 400

    payload, status = _evaluate_scan(str(data['technician_id']))
    return jsonify(payload), status


@app.route('/api/gate/status', methods=['GET'])
def gate_status():
    """
    Retorna o estado operacional completo da cancela: modo, última sincronização,
    idade do cache, número de técnicos em memória.
    Útil para monitorização e diagnóstico.
    """
    last_sync = network_mode.get("last_sync")
    cache_age_hours = None
    cache_expires_in_hours = None

    if last_sync:
        try:
            dt = datetime.fromisoformat(last_sync)
            age = (datetime.now(timezone.utc) - dt).total_seconds() / 3600
            cache_age_hours = round(age, 2)
            cache_expires_in_hours = round(max(0, CACHE_TTL_HOURS - age), 2)
        except Exception:
            pass

    mode = "ONLINE"
    if not cache_is_valid and not read_model:
        mode = "FAIL_SECURE"
    elif network_mode.get("cache_loaded_at"):
        mode = "OFFLINE_CACHE"

    return jsonify({
        "mode": mode,
        "cache_valid": cache_is_valid or bool(read_model),
        "cache_ttl_hours": CACHE_TTL_HOURS,
        "cache_age_hours": cache_age_hours,
        "cache_expires_in_hours": cache_expires_in_hours,
        "last_sync": last_sync,
        "technicians_in_memory": len(read_model),
        "cache_file": CACHE_FILE_PATH
    }), 200


@app.route('/api/debug/read_model', methods=['GET'])
def debug_read_model():
    """Endpoint utilitário: lista todo o estado da RAM."""
    return jsonify({
        "mode": network_mode,
        "read_model": read_model,
        "cache_valid": cache_is_valid
    }), 200


# ---------------------------------------------------------------------------
# CAMADA DE APRESENTAÇÃO — Dashboard de teste
# Página HTML autossuficiente + endpoints auxiliares /api/ui/* para os
# testers. Estes endpoints NÃO exigem HMAC (chamam a lógica interna) e por
# isso só são registados quando GATE_UI_ENABLED. Mantêm-se desativados em
# produção, onde só a API protegida fica exposta.
# ---------------------------------------------------------------------------

def _ui_guard():
    """Devolve uma resposta 404 se a UI estiver desativada, senão None."""
    if not GATE_UI_ENABLED:
        return jsonify({"error": "Dashboard disabled (GATE_UI_ENABLED=0)."}), 404
    return None


@app.route('/')
def dashboard():
    guard = _ui_guard()
    if guard:
        return guard
    return DASHBOARD_HTML, 200, {'Content-Type': 'text/html; charset=utf-8'}


@app.route('/api/ui/scan', methods=['POST'])
def ui_scan():
    """Scan acionado pelo botão do dashboard (mesma origem, sem HMAC)."""
    guard = _ui_guard()
    if guard:
        return guard
    data = request.json or {}
    technician_id = str(data.get('technician_id', '')).strip()
    if not technician_id:
        return jsonify({"error": "technician_id required."}), 400
    payload, status = _evaluate_scan(technician_id)
    return jsonify(payload), status


@app.route('/api/ui/seed', methods=['POST'])
def ui_seed():
    """
    Permite ao tester injetar um técnico com N ferramentas pendentes,
    para exercitar os cenários de autorização/bloqueio sem o Backend.
    """
    guard = _ui_guard()
    if guard:
        return guard
    data = request.json or {}
    technician_id = str(data.get('technician_id', '')).strip()
    if not technician_id:
        return jsonify({"error": "technician_id required."}), 400
    try:
        pending_tools = int(data.get('pending_tools', 0))
    except (TypeError, ValueError):
        return jsonify({"error": "pending_tools must be an integer."}), 400
    if pending_tools < 0:
        return jsonify({"error": "pending_tools must be >= 0."}), 400
    _apply_tools_update(technician_id, pending_tools)
    return jsonify({
        "message": "Technician seeded.",
        "technician_id": technician_id,
        "pending_tools": pending_tools
    }), 200


@app.route('/api/ui/sim', methods=['POST'])
def ui_sim():
    """
    Alterna o modo de operação simulado para o tester poder ver os três
    estados (ONLINE / OFFLINE_CACHE / FAIL_SECURE) sem esperar 8 horas
    nem desligar o Backend.
    """
    guard = _ui_guard()
    if guard:
        return guard
    global cache_is_valid
    mode = str((request.json or {}).get('mode', '')).lower()

    if mode == 'online':
        network_mode['online'] = True
        network_mode['cache_loaded_at'] = None
        network_mode['last_sync'] = datetime.now(timezone.utc).isoformat()
        if read_model:
            cache_is_valid = True
    elif mode == 'offline':
        # Backend indisponível: opera a partir do snapshot em cache
        network_mode['cache_loaded_at'] = datetime.now(timezone.utc).isoformat()
        network_mode['online'] = False
    elif mode == 'failsecure':
        # Cache expirado / sem dados -> bloquear todas as saídas
        cache_is_valid = False
        read_model.clear()
        network_mode['cache_loaded_at'] = None
        network_mode['online'] = False
    else:
        return jsonify({"error": "mode must be one of: online, offline, failsecure."}), 400

    logging.info(f"[SIM] Operating mode forced to: {mode.upper()}")
    return jsonify({"message": f"Simulated mode set to {mode}."}), 200


# ---------------------------------------------------------------------------
# HTML DO DASHBOARD (string autossuficiente — sem dependências externas)
# ---------------------------------------------------------------------------
DASHBOARD_HTML = """<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>TAP — Gate Simulator</title>
<style>
  :root {
    --green:#6DC02E; --green-dark:#4a8a1e; --dark:#1a2e0a; --grey:#f4f4f4;
    --white:#ffffff; --red:#e53935; --orange:#F97316; --blue:#1565C0; --ink:#1a1a1a;
  }
  * { box-sizing:border-box; }
  body { margin:0; font-family:"Courier New",Courier,monospace; background:var(--dark); color:var(--ink); }
  header {
    background:var(--green); color:#fff; padding:14px 22px;
    display:flex; align-items:center; justify-content:space-between;
  }
  header h1 { font-size:17px; margin:0; letter-spacing:.5px; }
  #modeBadge {
    font-weight:bold; font-size:13px; padding:6px 12px; border-radius:20px;
    background:#999; color:#fff; min-width:130px; text-align:center;
  }
  .wrap { display:grid; grid-template-columns:1.1fr .9fr; gap:16px; padding:16px 22px; max-width:1080px; }
  @media (max-width:820px){ .wrap{ grid-template-columns:1fr; } }
  .card { background:#fff; border-radius:10px; padding:16px 18px; box-shadow:0 2px 6px rgba(0,0,0,.25); }
  .card h2 { font-size:12px; color:#444; margin:0 0 10px; text-transform:uppercase; letter-spacing:1px; }

  /* Barrier visual */
  .stage { background:linear-gradient(#dff0c8,#eef7e0); border-radius:10px; overflow:hidden; }
  svg { width:100%; height:auto; display:block; }
  #boom { transform-origin:78px 70px; transition:transform .8s cubic-bezier(.2,.9,.3,1.2); }
  #boom.open { transform:rotate(-74deg); }
  .shake { animation:shake .45s; }
  @keyframes shake { 0%,100%{transform:translateX(0)} 20%{transform:translateX(-5px)} 60%{transform:translateX(5px)} }

  .result { text-align:center; padding:12px; margin-top:10px; border-radius:8px; background:#f4f4f4; }
  .result .big { font-size:20px; font-weight:bold; letter-spacing:1px; }
  .result .sub { font-size:13px; margin-top:4px; color:#555; }
  .result.ok   { background:#e8f5d9; } .result.ok .big{ color:var(--green-dark); }
  .result.block{ background:#fdecea; } .result.block .big{ color:var(--red); }
  .result.fail { background:#fff4eb; } .result.fail .big{ color:var(--orange); }

  label { font-size:11px; font-weight:bold; color:#555; display:block; margin:10px 0 4px; text-transform:uppercase; }
  input { width:100%; padding:9px; font-family:inherit; font-size:14px; border:1px solid #ccc; border-radius:6px; }
  .row { display:flex; gap:8px; }
  .row > * { flex:1; }
  button { font-family:inherit; font-weight:bold; cursor:pointer; border:none; border-radius:6px; padding:10px; font-size:13px; }
  .btn-scan { background:var(--green); color:#fff; font-size:16px; padding:14px; width:100%; margin-top:12px; }
  .btn-scan:hover { background:var(--green-dark); }
  .btn-sec { background:#eef2f6; color:#333; }
  .btn-sec:hover { background:#dde5ec; }
  .chips { display:flex; flex-wrap:wrap; gap:6px; margin-top:8px; }
  .chip { background:#f0fbe6; color:var(--green-dark); border:1px solid #d4ecb8; padding:4px 9px; border-radius:14px; font-size:12px; cursor:pointer; }
  .chip b { color:#888; font-weight:normal; }
  .sim { display:flex; gap:8px; }
  .sim button { flex:1; }
  .b-online{ background:#e8f5d9; color:var(--green-dark); }
  .b-offline{ background:#fff4eb; color:#c85a00; }
  .b-fail{ background:#fdecea; color:var(--red); }

  .meta { display:flex; gap:14px; flex-wrap:wrap; font-size:12px; color:#555; margin-top:8px; }
  .meta span b { color:#222; }

  #log { background:#0d1a05; color:#88cc44; border-radius:8px; padding:10px 12px; height:150px; overflow:auto; font-size:12px; line-height:1.6; }
  #log .ok{color:#88cc44} #log .block{color:#ff6b6b} #log .fail{color:#F9A03F} #log .warn{color:#ffd166} #log .info{color:#7aa2ff}
  footer { color:#9bb37e; font-size:11px; padding:4px 22px 18px; }
</style>
</head>
<body>
  <header>
    <h1>TAP Maintenance — Gate Simulator</h1>
    <div id="modeBadge">CHECKING…</div>
  </header>

  <div class="wrap">
    <!-- LEFT: visualization -->
    <div class="card">
      <h2>Security Gate</h2>
      <div class="stage">
        <svg viewBox="0 0 420 230" xmlns="http://www.w3.org/2000/svg">
          <!-- ground -->
          <rect x="0" y="196" width="420" height="34" fill="#cfe3a8"/>
          <line x1="0" y1="198" x2="420" y2="198" stroke="#a9c47e" stroke-width="2"/>
          <!-- road dashes beyond gate -->
          <line x1="150" y1="214" x2="410" y2="214" stroke="#fff" stroke-width="3" stroke-dasharray="14 12"/>
          <!-- rest post (boom rests here when down) -->
          <rect x="300" y="78" width="10" height="120" rx="2" fill="#7a7a7a"/>
          <!-- main post -->
          <rect x="68" y="66" width="22" height="132" rx="3" fill="#3a3a3a"/>
          <rect x="58" y="194" width="42" height="8" rx="2" fill="#2a2a2a"/>
          <!-- lamp -->
          <circle id="lamp" cx="79" cy="52" r="10" fill="#9e9e9e" stroke="#2a2a2a" stroke-width="2"/>
          <!-- boom -->
          <g id="boom">
            <rect x="78" y="63" width="230" height="14" rx="3" fill="#fff" stroke="#b01b1b" stroke-width="1"/>
            <rect x="78"  y="63" width="38" height="14" fill="#e53935"/>
            <rect x="154" y="63" width="38" height="14" fill="#e53935"/>
            <rect x="230" y="63" width="38" height="14" fill="#e53935"/>
            <circle cx="79" cy="70" r="6" fill="#222"/>
          </g>
          <!-- EXIT marker -->
          <text x="360" y="190" text-anchor="middle" font-size="13" font-family="Courier" fill="#6b8a3e" font-weight="bold">EXIT &#8594;</text>
        </svg>
      </div>
      <div id="result" class="result">
        <div class="big">READY</div>
        <div class="sub">Scan a technician card to test the gate.</div>
      </div>
      <div class="meta">
        <span>cache age: <b id="cacheAge">—</b></span>
        <span>expires in: <b id="expires">—</b></span>
        <span>in memory: <b id="count">0</b></span>
        <span>last sync: <b id="lastSync">—</b></span>
      </div>
    </div>

    <!-- RIGHT: controls -->
    <div class="card">
      <h2>RFID Scan</h2>
      <label>Technician ID</label>
      <input id="scanId" placeholder="e.g. T001" value="T001">
      <button class="btn-scan" onclick="scan()">SCAN CARD</button>
      <div class="chips" id="chips"></div>

      <h2 style="margin-top:20px">Seed technician (simulate Backend)</h2>
      <div class="row">
        <div>
          <label>Technician ID</label>
          <input id="seedId" placeholder="T001" value="T001">
        </div>
        <div>
          <label>Pending tools</label>
          <input id="seedPending" type="number" min="0" value="0">
        </div>
      </div>
      <button class="btn-sec" style="width:100%;margin-top:10px" onclick="seed()">SET STATE</button>

      <h2 style="margin-top:20px">Operating mode (simulate)</h2>
      <div class="sim">
        <button class="b-online"  onclick="sim('online')">ONLINE</button>
        <button class="b-offline" onclick="sim('offline')">OFFLINE CACHE</button>
        <button class="b-fail"    onclick="sim('failsecure')">FAIL-SECURE</button>
      </div>
    </div>
  </div>

  <div class="wrap" style="grid-template-columns:1fr">
    <div class="card">
      <h2>Event log</h2>
      <div id="log"></div>
    </div>
  </div>
  <footer>Read Model + Offline Cache · HMAC-protected API · this dashboard uses local /api/ui/* helpers (disable with GATE_UI_ENABLED=0)</footer>

<script>
  const $ = s => document.querySelector(s);
  const boom = $('#boom'), lamp = $('#lamp');
  let closeTimer = null;

  function log(msg, cls){
    const el = $('#log');
    const t = new Date().toLocaleTimeString();
    const line = document.createElement('div');
    line.className = cls || 'info';
    line.textContent = '[' + t + ']  ' + msg;
    el.prepend(line);
  }

  function setResult(big, sub, cls){
    const r = $('#result');
    r.className = 'result ' + (cls || '');
    r.querySelector('.big').textContent = big;
    r.querySelector('.sub').textContent = sub;
  }

  function openGate(){
    clearTimeout(closeTimer);
    boom.classList.add('open');
    lamp.setAttribute('fill', '#6DC02E');
    closeTimer = setTimeout(() => { boom.classList.remove('open'); refreshStatus(); }, 4000);
  }
  function blockGate(){
    boom.classList.remove('open');
    lamp.setAttribute('fill', '#e53935');
    boom.classList.remove('shake'); void boom.offsetWidth; boom.classList.add('shake');
  }

  const MODE_COLORS = { ONLINE:'#6DC02E', OFFLINE_CACHE:'#F97316', FAIL_SECURE:'#e53935', UNREACHABLE:'#999' };
  function setBadge(mode){
    const b = $('#modeBadge');
    b.textContent = mode.replace('_', ' ');
    b.style.background = MODE_COLORS[mode] || '#999';
  }

  async function refreshStatus(){
    try{
      const s = await (await fetch('/api/gate/status')).json();
      setBadge(s.mode);
      $('#cacheAge').textContent = s.cache_age_hours == null ? '—' : s.cache_age_hours + 'h';
      $('#expires').textContent  = s.cache_expires_in_hours == null ? '—' : s.cache_expires_in_hours + 'h';
      $('#count').textContent    = s.technicians_in_memory;
      $('#lastSync').textContent = s.last_sync ? new Date(s.last_sync).toLocaleTimeString() : '—';
      if(!boom.classList.contains('open')){
        lamp.setAttribute('fill', MODE_COLORS[s.mode] || '#9e9e9e');
      }
    }catch(e){ setBadge('UNREACHABLE'); }
  }

  async function refreshChips(){
    try{
      const d = await (await fetch('/api/debug/read_model')).json();
      const rm = d.read_model || {};
      const chips = $('#chips'); chips.innerHTML = '';
      Object.keys(rm).sort().forEach(id => {
        const c = document.createElement('span');
        c.className = 'chip';
        c.innerHTML = id + ' <b>(' + rm[id] + ')</b>';
        c.onclick = () => { $('#scanId').value = id; };
        chips.appendChild(c);
      });
    }catch(e){}
  }

  async function scan(){
    const id = $('#scanId').value.trim();
    if(!id){ log('Enter a technician ID to scan.', 'warn'); return; }
    try{
      const r = await fetch('/api/ui/scan', {
        method:'POST', headers:{'Content-Type':'application/json'},
        body: JSON.stringify({technician_id:id})
      });
      const b = await r.json();
      if(b.authorized){
        openGate();
        setResult('ACCESS AUTHORIZED', id + ' may exit. Gate open.', 'ok');
        log('SCAN ' + id + ' -> AUTHORIZED (' + b.mode + ')', 'ok');
      } else if(b.mode === 'FAIL_SECURE'){
        blockGate();
        setResult('FAIL-SECURE', 'All exits blocked — contact supervisor.', 'fail');
        log('SCAN ' + id + ' -> FAIL-SECURE (all blocked)', 'fail');
      } else {
        blockGate();
        setResult('EXIT BLOCKED', b.pending_tools + ' tool(s) pending — return them first.', 'block');
        log('SCAN ' + id + ' -> BLOCKED (' + b.pending_tools + ' pending)', 'block');
      }
    }catch(e){ log('Scan failed: ' + e, 'block'); }
    refreshStatus(); refreshChips();
  }

  async function seed(){
    const id = $('#seedId').value.trim();
    const p  = parseInt($('#seedPending').value, 10) || 0;
    if(!id){ log('Enter a technician ID to seed.', 'warn'); return; }
    try{
      await fetch('/api/ui/seed', {
        method:'POST', headers:{'Content-Type':'application/json'},
        body: JSON.stringify({technician_id:id, pending_tools:p})
      });
      log('SEED ' + id + ' = ' + p + ' pending tool(s)', 'info');
    }catch(e){ log('Seed failed: ' + e, 'block'); }
    refreshStatus(); refreshChips();
  }

  async function sim(mode){
    try{
      await fetch('/api/ui/sim', {
        method:'POST', headers:{'Content-Type':'application/json'},
        body: JSON.stringify({mode:mode})
      });
      log('MODE -> ' + mode.toUpperCase(), 'warn');
    }catch(e){ log('Sim failed: ' + e, 'block'); }
    refreshStatus();
  }

  // initial paint + polling
  refreshStatus(); refreshChips();
  setInterval(refreshStatus, 3000);
  log('Dashboard ready.', 'info');
</script>
</body>
</html>"""


# ---------------------------------------------------------------------------
# ARRANQUE
# ---------------------------------------------------------------------------

if __name__ == '__main__':
    port = int(os.environ.get('PORT', 5001))
    logging.info(f"Starting Gate Simulator (Read Model + Offline Cache) on port {port}...")
    logging.info(f"Cache TTL: {CACHE_TTL_HOURS}h | Cache path: {CACHE_FILE_PATH}")
    if GATE_UI_ENABLED:
        logging.info(f"Tester dashboard enabled at http://localhost:{port}/ (set GATE_UI_ENABLED=0 to disable)")
    app.run(host='0.0.0.0', port=port)
