import os
import json
import time
import logging
import threading
from datetime import datetime, timezone
from flask import Flask, request, jsonify

app = Flask(__name__)
logging.basicConfig(level=logging.INFO, format='%(asctime)s - %(levelname)s - %(message)s')

# ---------------------------------------------------------------------------
# CONFIGURAÇÃO
# ---------------------------------------------------------------------------
CACHE_FILE_PATH = os.environ.get('CACHE_FILE_PATH', '/app/data/gate_cache.json')
CACHE_TTL_HOURS = int(os.environ.get('CACHE_TTL_HOURS', 8))   # 1 turno = 8h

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
# ENDPOINTS
# ---------------------------------------------------------------------------

@app.route('/api/webhook/tools_updated', methods=['POST'])
def tools_updated():
    """
    Webhook chamado assincronamente pelo Backend sempre que
    há uma alteração no número de ferramentas pendentes de um técnico.
    Atualiza o Read Model RAM e persiste o snapshot em disco.
    """
    global cache_is_valid
    data = request.json
    if not data or 'technician_id' not in data or 'pending_tools' not in data:
        return jsonify({"error": "Invalid payload. Required 'technician_id' and 'pending_tools'."}), 400

    technician_id = str(data['technician_id'])
    pending_tools = int(data['pending_tools'])

    read_model[technician_id] = pending_tools
    now_iso = datetime.now(timezone.utc).isoformat()
    network_mode["last_sync"] = now_iso
    network_mode["online"] = True
    cache_is_valid = True

    logging.info(f"Read Model Updated -> Technician: {technician_id} | Pending: {pending_tools}")

    # Persistir snapshot em disco após cada atualização
    persist_cache()

    return jsonify({
        "message": "Read model updated successfully.",
        "state": read_model[technician_id],
        "persisted": True
    }), 200


@app.route('/api/gate/scan', methods=['POST'])
def scan_rfid():
    """
    Simula a leitura de um cartão RFID pela cancela física.
    
    Modos de Operação:
    - ONLINE:        Consulta RAM em tempo real (latência ultra-baixa).
    - OFFLINE/CACHE: Opera com o último snapshot válido do disco (até CACHE_TTL_HOURS).
    - FAIL-SECURE:   Se o cache expirou, bloqueia TODAS as saídas e emite alerta.
    """
    global cache_is_valid
    data = request.json
    if not data or 'technician_id' not in data:
        return jsonify({"error": "Invalid payload. Required 'technician_id'."}), 400

    technician_id = str(data['technician_id'])

    # ── MODO FAIL-SECURE: cache expirado e sem sincronização recente ──────────
    if not cache_is_valid and not read_model:
        logging.critical(
            f"RFID Scan [{technician_id}] -> FAIL-SECURE ACTIVE. "
            "No valid data. Exit BLOCKED by security protocol."
        )
        return jsonify({
            "technician_id": technician_id,
            "authorized": False,
            "mode": "FAIL_SECURE",
            "message": "System in maximum security mode (network unavailable and cache expired). "
                       "Contact the Shift Supervisor.",
            "pending_tools": None
        }), 503  # Service Unavailable — falha intencional de segurança

    # ── MODO NORMAL (online) ou OFFLINE COM CACHE VÁLIDO ─────────────────────
    pending_tools = read_model.get(technician_id, 0)
    authorized = (pending_tools == 0)

    # Determinar modo atual para incluir na resposta
    is_online = network_mode["online"] and network_mode.get("cache_loaded_at") is None
    mode_label = "ONLINE" if is_online else "OFFLINE_CACHE"

    if authorized:
        logging.info(
            f"RFID Scan [{technician_id}] -> ACCESS AUTHORIZED "
            f"(mode: {mode_label}, 0 pending tools)"
        )
        return jsonify({
            "technician_id": technician_id,
            "authorized": True,
            "mode": mode_label,
            "message": "Exit Authorized. Gate Open.",
            "pending_tools": 0
        }), 200
    else:
        logging.warning(
            f"RFID Scan [{technician_id}] -> ACCESS BLOCKED "
            f"(mode: {mode_label}, {pending_tools} pending tool(s))"
        )
        return jsonify({
            "technician_id": technician_id,
            "authorized": False,
            "mode": mode_label,
            "message": "Exit Blocked. Return tools before exiting.",
            "pending_tools": pending_tools
        }), 403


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
# ARRANQUE
# ---------------------------------------------------------------------------

if __name__ == '__main__':
    port = int(os.environ.get('PORT', 5001))
    logging.info(f"Starting Gate Simulator (Read Model + Offline Cache) on port {port}...")
    logging.info(f"Cache TTL: {CACHE_TTL_HOURS}h | Cache path: {CACHE_FILE_PATH}")
    app.run(host='0.0.0.0', port=port)
