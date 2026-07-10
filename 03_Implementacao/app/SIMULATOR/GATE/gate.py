"""
GATE Simulator Component for TAP Maintenance.

This module provides a Flask-based simulator for the security gate.
It validates RFID scans of technicians leaving the premises, ensuring
they have no pending tools. It uses an offline cache to tolerate network
disruptions, operating in FAIL-SECURE mode when the cache expires.
"""

import os
import json
import time
import hmac
import base64
import hashlib
import logging
import threading
import requests
from pathlib import Path
from functools import wraps
from datetime import datetime, timezone
from flask import Flask, request, jsonify

try:
    from dotenv import load_dotenv

    load_dotenv(dotenv_path=Path(__file__).parent.parent / ".env")
except ImportError:
    pass
app = Flask(__name__)
logging.basicConfig(level=logging.INFO, format='%(asctime)s - %(levelname)s - %(message)s')
CACHE_FILE_PATH = os.environ.get('CACHE_FILE_PATH', '/app/data/gate_cache.json')
CACHE_TTL_HOURS = float(os.environ.get('CACHE_TTL_HOURS', 8))
GATE_UI_ENABLED = os.environ.get('GATE_UI_ENABLED', '1') == '1'
_raw_secret = os.environ.get('GATE_HMAC_SECRET') or os.environ.get('HMAC_SECRET')
if not _raw_secret:
    raise RuntimeError(
        "HMAC_SECRET not found. Define it in app/SIMULATOR/.env or as an environment variable."
    )
HMAC_SECRET = _raw_secret
HMAC_MAX_SKEW_MS = int(os.environ.get('HMAC_MAX_SKEW_MS', 5 * 60 * 1000))
API_BASE = os.environ.get('BACKEND_URL', 'http://localhost:8080')
LIVENESS_PING_INTERVAL_S = int(os.environ.get('LIVENESS_PING_INTERVAL_S', 30))


def require_hmac(f):
    """
    Decorator to enforce HMAC authentication on incoming requests.

    Validates 'X-STC-Signature', 'X-STC-Timestamp', and 'X-STC-Nonce' headers
    against the request body to prevent replay attacks and unauthorized access.

    Args:
        f (callable): The Flask route function to wrap.

    Returns:
        callable: The wrapped function enforcing security.
    """

    @wraps(f)
    def wrapper(*args, **kwargs):
        """
        Extract authentication headers
        """
        sig = request.headers.get('X-STC-Signature', '')
        ts = request.headers.get('X-STC-Timestamp', '')
        nonce = request.headers.get('X-STC-Nonce', '')
        body = request.get_data(as_text=True)
        if not (sig and ts and nonce):
            logging.warning("HMAC rejected: missing authentication headers.")
            return jsonify({"error": "Missing HMAC authentication headers."}), 401

        # Validate timestamp skew to prevent replay attacks
        try:
            skew = abs(int(time.time() * 1000) - int(ts))
        except ValueError:
            logging.warning("HMAC rejected: malformed timestamp.")
            return jsonify({"error": "Malformed timestamp."}), 401

        if skew > HMAC_MAX_SKEW_MS:
            logging.warning(f"HMAC rejected: stale timestamp (skew {skew} ms).")
            return jsonify({"error": "Stale timestamp."}), 401

        # Recompute the expected HMAC signature
        expected = base64.b64encode(
            hmac.new(
                HMAC_SECRET.encode('utf-8'),
                f"{ts}{nonce}{body}".encode('utf-8'),
                hashlib.sha256
            ).digest()
        ).decode('utf-8')

        # Securely compare signatures
        if not hmac.compare_digest(sig, expected):
            logging.warning("HMAC rejected: invalid signature.")
            return jsonify({"error": "Invalid signature."}), 401

        return f(*args, **kwargs)

    return wrapper


read_model: dict[str, int] = {}
network_mode = {
    "online": True,
    "last_sync": None,
    "cache_loaded_at": None,
}


def _ensure_cache_dir():
    """
    Ensure the directory for the cache file exists.

    Creates the directory path recursively if it is missing.
    """
    os.makedirs(os.path.dirname(CACHE_FILE_PATH), exist_ok=True)


def persist_cache():
    """
    Persist the in-memory read model to the disk cache.

    Writes the current state of technicians and their pending tool counts
    to a JSON file along with a timestamp and TTL information.
    """
    try:
        _ensure_cache_dir()

        # Prepare the cache payload with metadata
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
    Load the cached read model from disk into memory.

    Reads the JSON cache file and checks its age against the TTL. If the cache
    is expired, deletes the cache and enforces FAIL-SECURE mode.

    Returns:
        bool: True if the cache was successfully loaded and is valid, False otherwise.
    """
    global read_model, network_mode

    if not os.path.exists(CACHE_FILE_PATH):
        logging.warning("No cache found on disk. Read Model started empty.")
        return False

    try:
        with open(CACHE_FILE_PATH, 'r', encoding='utf-8') as f:
            payload = json.load(f)

        # Validate cache age
        persisted_at = datetime.fromisoformat(payload["persisted_at"])
        age_hours = (datetime.now(timezone.utc) - persisted_at).total_seconds() / 3600

        if age_hours > CACHE_TTL_HOURS:
            logging.critical(
                f"Cache expired! It was {age_hours:.1f}h old (maximum: {CACHE_TTL_HOURS}h). "
                f"Operating in FAIL-SECURE mode — all exits blocked."
            )
            os.remove(CACHE_FILE_PATH)
            return False

        # Load valid cache into memory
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


cache_is_valid = load_cache_from_disk()
if not cache_is_valid and not read_model:
    logging.warning("System without valid cache. In Fail-Secure until first synchronization with the Backend.")

# Manual override used only by the dashboard's "Operating mode" toggle, to
# demonstrate fail-secure behavior on demand without waiting for a real TTL
# expiry. Does not touch read_model or the disk cache — purely a display/
# evaluation override.
simulated_expired = False


def _apply_tools_update(technician_id: str, pending_tools: int):
    """
    Apply a tools update to the in-memory read model.

    Updates the pending tool count for a given technician and marks the
    system as online, then persists the new state to disk.

    Args:
        technician_id (str): The ID of the technician.
        pending_tools (int): The current count of pending tools.
    """
    global cache_is_valid

    # Update state and network mode
    read_model[technician_id] = pending_tools
    network_mode["last_sync"] = datetime.now(timezone.utc).isoformat()
    network_mode["online"] = True
    # A live webhook from the backend proves connectivity: leave OFFLINE_CACHE mode.
    # Otherwise the gate would keep reporting OFFLINE_CACHE forever after any
    # startup cache load, even while receiving real-time updates.
    network_mode["cache_loaded_at"] = None
    cache_is_valid = True

    logging.info(f"Read Model Updated -> Technician: {technician_id} | Pending: {pending_tools}")
    persist_cache()


def _refresh_liveness():
    """
    Refresh the cache freshness timestamp to reflect confirmed backend
    connectivity, without changing any technician's pending-tools state.

    Without this, the TTL clock only resets when a webhook actually changes
    someone's tool count (_apply_tools_update). A quiet backend with nothing
    happening for CACHE_TTL_HOURS would then look identical to a backend
    that's been unreachable for the same period, and the gate would
    incorrectly fall back to FAIL-SECURE even though it was online the whole
    time. This function is called after a successful /ping, decoupling
    "backend is reachable" from "backend sent me new data".
    """
    global cache_is_valid

    network_mode["last_sync"] = datetime.now(timezone.utc).isoformat()
    network_mode["online"] = True
    network_mode["cache_loaded_at"] = None
    cache_is_valid = True

    persist_cache()


def _liveness_loop():
    """
    Periodically pings the backend's /ping endpoint in the background.

    On a successful response, treats that as proof of connectivity and
    refreshes the cache's freshness via _refresh_liveness(), independently
    of whether any technician's tool state actually changed.
    """
    ping_url = f"{API_BASE}/ping"
    while True:
        try:
            r = requests.get(ping_url, timeout=3)
            if r.status_code == 200:
                _refresh_liveness()
        except Exception:
            pass
        time.sleep(LIVENESS_PING_INTERVAL_S)


def _current_mode_label() -> str:
    """
    Determine the current operating mode label of the gate.

    Returns:
        str: 'ONLINE' if connected to backend, or 'OFFLINE_CACHE' if running from cache.
    """
    is_online = network_mode["online"] and network_mode.get("cache_loaded_at") is None
    return "ONLINE" if is_online else "OFFLINE_CACHE"


def _evaluate_scan(technician_id: str):
    """
    Evaluate an RFID scan to determine exit authorization.

    Checks the pending tools count for the technician. Rejects exit if
    the system is in FAIL-SECURE mode or if the technician has unreturned tools.

    Args:
        technician_id (str): The ID of the scanned technician.

    Returns:
        tuple: A tuple containing a dictionary response payload and an HTTP status code.
    """
    # Manual demo override: force fail-secure regardless of real cache state.
    if simulated_expired:
        logging.critical(
            f"RFID Scan [{technician_id}] -> SIMULATED EXPIRED CACHE. "
            "Exit BLOCKED (fail-secure demo)."
        )
        return ({
                    "technician_id": technician_id,
                    "authorized": False,
                    "mode": "FAIL_SECURE",
                    "message": "Simulated expired cache (fail-secure demo). "
                               "Contact the Shift Supervisor.",
                    "pending_tools": None
                }, 503)

    # Block immediately if in fail-secure mode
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

    pending_tools = read_model.get(technician_id, 0)
    authorized = (pending_tools == 0)
    mode_label = _current_mode_label()

    # Authorize exit if no pending tools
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

    # Block exit if there are unreturned tools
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


@app.route('/api/webhook/tools_updated', methods=['POST'])
@require_hmac
def tools_updated():
    """
    Webhook endpoint to receive updates from the backend about pending tools.

    Expects a JSON payload with 'technician_id' and 'pending_tools'. Updates
    the local read model and disk cache.

    Returns:
        Response: A Flask JSON response indicating success or failure.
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
    Endpoint for hardware RFID scanner to request authorization.

    Expects a JSON payload with the 'technician_id'. Determines whether
    the gate should open based on the technician's pending tools.

    Returns:
        Response: A Flask JSON response with the scan evaluation result.
    """
    data = request.json
    if not data or 'technician_id' not in data:
        return jsonify({"error": "Invalid payload. Required 'technician_id'."}), 400

    payload, status = _evaluate_scan(str(data['technician_id']))
    return jsonify(payload), status


@app.route('/api/gate/status', methods=['GET'])
def gate_status():
    """
    Retrieve the current status of the gate and its cache.

    Provides information about operating mode, cache age, cache expiration,
    and the number of technicians stored in the local read model.

    Returns:
        Response: A Flask JSON response containing status metrics.
    """
    last_sync = network_mode.get("last_sync")
    cache_age_hours = None
    cache_expires_in_hours = None

    # Calculate cache age and expiration if last sync is available
    if last_sync:
        try:
            dt = datetime.fromisoformat(last_sync)
            age = (datetime.now(timezone.utc) - dt).total_seconds() / 3600
            cache_age_hours = round(age, 2)
            cache_expires_in_hours = round(max(0, CACHE_TTL_HOURS - age), 2)
        except Exception:
            pass

    # Determine precise operating mode
    mode = "ONLINE"
    if simulated_expired:
        mode = "FAIL_SECURE"
    elif not cache_is_valid and not read_model:
        mode = "FAIL_SECURE"
    elif network_mode.get("cache_loaded_at"):
        mode = "OFFLINE_CACHE"

    if simulated_expired:
        cache_expires_in_hours = 0

    return jsonify({
        "mode": mode,
        "cache_valid": cache_is_valid or bool(read_model),
        "cache_ttl_hours": CACHE_TTL_HOURS,
        "cache_age_hours": cache_age_hours,
        "cache_expires_in_hours": cache_expires_in_hours,
        "last_sync": last_sync,
        "technicians_in_memory": len(read_model),
        "cache_file": CACHE_FILE_PATH,
        "simulated_expired": simulated_expired
    }), 200


@app.route('/api/debug/read_model', methods=['GET'])
def debug_read_model():
    """
    Retrieve the raw content of the read model for debugging purposes.

    Returns:
        Response: A Flask JSON response containing the full read model and system mode.
    """
    return jsonify({
        "mode": network_mode,
        "read_model": read_model,
        "cache_valid": cache_is_valid
    }), 200


def _ui_guard():
    """
    Guard function to block UI endpoints when the UI is disabled.

    Returns:
        Response: A Flask JSON error response if disabled, None otherwise.
    """
    if not GATE_UI_ENABLED:
        return jsonify({"error": "Dashboard disabled (GATE_UI_ENABLED=0)."}), 404
    return None


@app.route('/')
def dashboard():
    """
    Serve the gate simulator interactive dashboard HTML.

    Returns:
        Response: A Flask response containing the UI HTML, or an error if disabled.
    """
    guard = _ui_guard()
    if guard:
        return guard
    return DASHBOARD_HTML, 200, {'Content-Type': 'text/html; charset=utf-8'}


@app.route('/api/ui/scan', methods=['POST'])
def ui_scan():
    guard = _ui_guard()
    if guard:
        return guard
    data = request.json or {}
    technician_id = str(data.get('technician_id', '')).strip()
    if not technician_id:
        return jsonify({"error": "technician_id required."}), 400
    payload, status = _evaluate_scan(technician_id)
    return jsonify(payload), status


@app.route('/api/ui/mode', methods=['POST'])
def ui_mode():
    """
    Toggles the dashboard's manual operating-mode override.

    'regular' clears the override, so scans are evaluated from real gate
    state (real cache/read_model). 'expired' forces every scan to behave as
    if the cache TTL had already expired (fail-secure), for demonstration
    purposes, without touching real state or waiting for a real TTL.
    """
    guard = _ui_guard()
    if guard:
        return guard
    global simulated_expired
    mode = str((request.json or {}).get('mode', '')).lower()
    if mode == 'regular':
        simulated_expired = False
    elif mode == 'expired':
        simulated_expired = True
    else:
        return jsonify({"error": "mode must be one of: regular, expired."}), 400
    logging.info(f"[SIM] Operating mode forced to: {mode.upper()}")
    return jsonify({"message": f"Operating mode set to {mode}.", "simulated_expired": simulated_expired}), 200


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
  .b-fail{ background:#fdecea; color:var(--red); }
  .meta { display:flex; gap:14px; flex-wrap:wrap; font-size:12px; color:#555; margin-top:8px; }
  .meta span b { color:#222; }
  .meta span b.crossed { text-decoration: line-through; color:#c0392b; }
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
      <h2 style="margin-top:20px">Operating mode</h2>
      <div class="sim">
        <button class="b-online" onclick="mode('regular')">REGULAR</button>
        <button class="b-fail"   onclick="mode('expired')">EXPIRED CACHE (SIMULATED)</button>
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
      const expiresEl = $('#expires');
      if (s.simulated_expired) {
        expiresEl.textContent = '0h';
        expiresEl.classList.add('crossed');
      } else {
        expiresEl.textContent = s.cache_expires_in_hours == null ? '—' : s.cache_expires_in_hours + 'h';
        expiresEl.classList.remove('crossed');
      }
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
  async function mode(m){
    try{
      await fetch('/api/ui/mode', {
        method:'POST', headers:{'Content-Type':'application/json'},
        body: JSON.stringify({mode:m})
      });
      log('MODE -> ' + m.toUpperCase(), 'warn');
    }catch(e){ log('Mode change failed: ' + e, 'block'); }
    refreshStatus();
  }
  // initial paint + polling
  refreshStatus(); refreshChips();
  setInterval(refreshStatus, 3000);
  log('Dashboard ready.', 'info');
</script>
</body>
</html>"""
if __name__ == '__main__':
    port = int(os.environ.get('PORT', 5001))
    logging.info(f"Starting Gate Simulator (Read Model + Offline Cache) on port {port}...")
    logging.info(f"Cache TTL: {CACHE_TTL_HOURS}h | Cache path: {CACHE_FILE_PATH}")
    if GATE_UI_ENABLED:
        logging.info(f"Tester dashboard enabled at http://localhost:{port}/ (set GATE_UI_ENABLED=0 to disable)")
    logging.info(f"Liveness ping to {API_BASE}/ping every {LIVENESS_PING_INTERVAL_S}s")
    threading.Thread(target=_liveness_loop, daemon=True).start()
    app.run(host='0.0.0.0', port=port)
