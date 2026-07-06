import tkinter as tk
from tkinter import ttk, messagebox
import requests
import json
from datetime import datetime
import threading
import time
import os
import hmac
import hashlib
import uuid
import base64
from pathlib import Path

try:
    from dotenv import load_dotenv
    load_dotenv(dotenv_path=Path(__file__).parent.parent / ".env")
except ImportError:
    pass

try:
    from flask import Flask, request as flask_request, jsonify
    FLASK_AVAILABLE = True
except ImportError:
    FLASK_AVAILABLE = False

API_BASE          = os.environ.get("BACKEND_URL", "http://localhost:8080")
API_COLLABORATORS = f"{API_BASE}/employees"
API_CABINETS      = f"{API_BASE}/cabinets"
LOCK_SERVER_PORT  = 5000
HR_SYNC_URL       = f"{API_BASE}/employees"


def _load_hmac_secret() -> str:
    """Loads the HMAC secret from the environment.

    Returns:
        str: The HMAC secret key for signature generation.

    Raises:
        RuntimeError: If neither CABINET_HMAC_SECRET nor HMAC_SECRET is defined.
    """
    secret = os.getenv("CABINET_HMAC_SECRET") or os.getenv("HMAC_SECRET")
    if not secret:
        raise RuntimeError(
            "HMAC_SECRET not found. Define it in app/SIMULATOR/.env or as an environment variable."
        )
    return secret

HMAC_SECRET = _load_hmac_secret()

GREEN       = "#6DC02E"
GREEN_DARK  = "#4a8a1e"
GREEN_LIGHT = "#e8f5d9"
DARK        = "#1a2e0a"
GREY        = "#f4f4f4"
WHITE       = "#ffffff"
RED         = "#e53935"
ORANGE      = "#F97316"
BLUE        = "#1565C0"

MOCK_EMPLOYEES = [
    {"id": "T001", "firstName": "Ana",    "lastName": "Silva",    "role": "TECHNICIAN"},
    {"id": "T002", "firstName": "Bruno",  "lastName": "Costa",    "role": "TECHNICIAN"},
    {"id": "T003", "firstName": "Diana",  "lastName": "Ferreira", "role": "TECHNICIAN"},
    {"id": "A001", "firstName": "Carlos", "lastName": "Melo",     "role": "ADMIN"},
    {"id": "A002", "firstName": "Filipa", "lastName": "Nunes",    "role": "ADMIN"},
]

MOCK_CABINETS = [
    {"id": "A1", "location": "Hangar 1 - Zona Norte", "networkStatus": "ONLINE",  "ipAddress": "127.0.0.1"},
    {"id": "A2", "location": "Hangar 1 - Zona Sul",   "networkStatus": "ONLINE",  "ipAddress": None},
    {"id": "B1", "location": "Hangar 2 - Estruturas", "networkStatus": "ONLINE",  "ipAddress": None},
    {"id": "B2", "location": "Hangar 2 - Motores",    "networkStatus": "ONLINE",  "ipAddress": None},
]

MOCK_CABINET_TOOLS = {
    "A1": [
        {"id": "TOOL-A1-01", "description": "Chave de Roquete 3/8",  "currentStatus": "IN_CABINET"},
        {"id": "TOOL-A1-02", "description": "Torquimetro 20-100 Nm", "currentStatus": "IN_CABINET"},
        {"id": "TOOL-A1-03", "description": "Multimetro Digital",     "currentStatus": "IN_CABINET"},
        {"id": "TOOL-A1-04", "description": "Chave de Fendas PH2",   "currentStatus": "IN_CABINET"},
        {"id": "TOOL-A1-05", "description": "Alicate Universal",      "currentStatus": "IN_CABINET"},
        {"id": "TOOL-A1-06", "description": "Lanterna LED",           "currentStatus": "IN_CABINET"},
    ],
    "A2": [
        {"id": "TOOL-A2-01", "description": "Berbequim Eletrico",    "currentStatus": "IN_CABINET"},
        {"id": "TOOL-A2-02", "description": "Nivel de Bolha",        "currentStatus": "IN_CABINET"},
        {"id": "TOOL-A2-03", "description": "Fita Metrica 5m",       "currentStatus": "IN_CABINET"},
        {"id": "TOOL-A2-04", "description": "Espelho de Inspeccao",  "currentStatus": "IN_CABINET"},
    ],
    "B1": [
        {"id": "TOOL-B1-01", "description": "Alicate de Corte",      "currentStatus": "IN_CABINET"},
        {"id": "TOOL-B1-02", "description": "Chave Estrela T40",     "currentStatus": "IN_CABINET"},
        {"id": "TOOL-B1-03", "description": "Osciloscopio Portatil", "currentStatus": "IN_CABINET"},
        {"id": "TOOL-B1-04", "description": "Medidor de Espessura",  "currentStatus": "IN_CABINET"},
    ],
    "B2": [
        {"id": "TOOL-B2-01", "description": "Chave de Caixa 13mm",  "currentStatus": "IN_CABINET"},
        {"id": "TOOL-B2-02", "description": "Chave de Caixa 17mm",  "currentStatus": "IN_CABINET"},
        {"id": "TOOL-B2-03", "description": "Roquete 1/2",          "currentStatus": "IN_CABINET"},
        {"id": "TOOL-B2-04", "description": "Chave Allen Set",      "currentStatus": "IN_CABINET"},
    ],
}

_simulator_app = None


def _create_flask_app():
    """Creates and configures the Flask application for external locks.

    Returns:
        Flask: The configured Flask application instance.
    """
    app = Flask(__name__)

    @app.route("/lock", methods=["PUT"])
    def remote_lock():
        """Handles remote lock requests from the server.

        Returns:
            tuple: JSON response and HTTP status code.
        """
        data = flask_request.get_json(silent=True) or {}
        cid = data.get("cabinetId", "?")
        
        # Dispatch the remote lock event to the main tkinter thread
        if _simulator_app:
            _simulator_app.after(0, lambda: _simulator_app.on_remote_lock(cid))
        return jsonify({"status": "locked", "cabinetId": cid}), 200

    @app.route("/status", methods=["GET"])
    def status():
        """Retrieves the current lock status of the simulator.

        Returns:
            tuple: JSON response with lock status and HTTP status code.
        """
        locked = _simulator_app.is_locked if _simulator_app else False
        return jsonify({"locked": locked, "port": LOCK_SERVER_PORT}), 200

    return app


def _run_flask(app):
    """Runs the Flask application server on a separate thread.

    Args:
        app (Flask): The Flask application instance to run.
    """
    import logging
    # Suppress verbose werkzeug logging
    logging.getLogger("werkzeug").setLevel(logging.ERROR)
    app.run(host="0.0.0.0", port=LOCK_SERVER_PORT, threaded=True)


class CabinetSimulator(tk.Tk):
    """Tkinter-based GUI for simulating a tool cabinet.

    Provides a graphical interface to simulate user interactions such as
    opening/closing the cabinet, synchronizing with the backend API,
    and handling remote lock commands.
    """

    def __init__(self):
        """Initializes the CabinetSimulator and its UI components."""
        super().__init__()

        global _simulator_app
        _simulator_app = self

        self.title("TAP — Cabinet Simulator")
        screen_h = self.winfo_screenheight()
        win_h = min(920, screen_h - 80)
        self.geometry(f"620x{win_h}")
        self.minsize(560, 480)
        self.resizable(True, True)
        self.configure(bg=DARK)

        self.collaborators    = []
        self.cabinets         = []
        self.current_tools    = []
        self.is_locked        = False
        self._tool_check_vars = {}
        self._api_ok          = False

        self.event_queue = self._load_queue()
        self._build_ui()
        self._start_lock_server()
        self._start_background_tasks()
        self._load_data_from_api()

    def _generate_hmac(self, timestamp: str, nonce: str, body: str) -> str:
        """Generates an HMAC-SHA256 signature for API requests.

        Args:
            timestamp (str): The Unix timestamp of the request in ms.
            nonce (str): A unique UUID string for the request.
            body (str): The serialized JSON body of the request.

        Returns:
            str: Base64-encoded HMAC signature.
        """
        data = f"{timestamp}{nonce}{body}"
        signature = hmac.new(
            HMAC_SECRET.encode("utf-8"),
            data.encode("utf-8"),
            hashlib.sha256
        ).digest()
        return base64.b64encode(signature).decode("utf-8")

    def _hmac_get_headers(self, body: str = "") -> dict:
        """Constructs headers containing HMAC authentication details.

        Args:
            body (str, optional): The request body. Defaults to empty string.

        Returns:
            dict: The headers required for secure API communication.
        """
        timestamp = str(int(time.time() * 1000))
        nonce = str(uuid.uuid4())
        signature = self._generate_hmac(timestamp, nonce, body)

        return {
            "Content-Type": "application/json",
            "X-STC-Signature": signature,
            "X-STC-Timestamp": timestamp,
            "X-STC-Nonce": nonce,
        }

    def _load_queue(self):
        """Loads offline events from local storage.

        Returns:
            list: List of stored events, or an empty list if none exist.
        """
        if os.path.exists("local_queue.json"):
            try:
                with open("local_queue.json", "r") as f:
                    return json.load(f)
            except Exception:
                return []
        return []

    def _save_queue(self):
        """Saves current offline events to local storage."""
        try:
            with open("local_queue.json", "w") as f:
                json.dump(self.event_queue, f)
        except Exception as e:
            self.after(0, lambda err=e: self._log(f"Error saving queue: {err}", color="red"))

    def _push_to_queue(self, event_dict):
        """Pushes an event to the local queue and saves it.

        Args:
            event_dict (dict): The event to queue.
        """
        self.event_queue.append(event_dict)
        self._save_queue()
        self._log(f"  [OFFLINE] Event retained locally (Queue: {len(self.event_queue)})", color="orange")

    def _start_background_tasks(self):
        """Starts backend communication threads."""
        threading.Thread(target=self._heartbeat_loop, daemon=True).start()
        threading.Thread(target=self._sync_loop, daemon=True).start()
        threading.Thread(target=self._reload_loop, daemon=True).start()

    def _reload_loop(self):
        """Recovers from mock mode automatically.

        The simulator loads data once at startup, but the backend (Spring Boot)
        can take tens of seconds to boot. When the first load happens before the
        API is up, the UI falls back to mock data and — previously — stayed there
        until the user pressed Reload manually. This loop keeps retrying while
        the app is in mock mode, so it switches to live data as soon as the
        backend answers, then goes quiet.
        """
        while True:
            time.sleep(8)
            if not self._api_ok:
                self.after(0, self._load_data_from_api)

    def _heartbeat_loop(self):
        """Sends periodic heartbeat signals to the backend server."""
        while True:
            # Fall back to MOCK_CABINETS if cabinets failed to load
            cabinets_to_ping = self.cabinets if self.cabinets else MOCK_CABINETS
            for cab in cabinets_to_ping:
                cid = cab.get("id")
                if cid:
                    try:
                        requests.post(f"{API_CABINETS}/{cid}/heartbeat", timeout=2, headers=self._hmac_get_headers())
                    except Exception:
                        pass
            time.sleep(5)

    def _sync_loop(self):
        """Continuously attempts to synchronize queued offline events."""
        while True:
            if self.event_queue:
                event = self.event_queue[0]
                try:
                    # Compact JSON representation for consistent hashing
                    body_str = json.dumps(event["payload"], separators=(',', ':'))
                    r = requests.post(event["url"], data=body_str, timeout=5,
                                      headers=self._hmac_get_headers(body_str))
                    
                    if r.status_code in (200, 201, 202):
                        self.after(0, lambda e=event: self._log(f"  SYNC OK: POST {e['url'].split('/cabinets/')[-1]}", color="green"))
                        self.event_queue.pop(0)
                        self._save_queue()
                        if event.get("refresh_cid"):
                            self.after(800, lambda c=event["refresh_cid"]: self._fetch_cabinet_tools(c))
                    else:
                        self.after(0, lambda code=r.status_code: self._log(f"  SYNC HTTP ERROR {code}", color="red"))
                        time.sleep(5)

                except requests.exceptions.ConnectionError:
                    time.sleep(5)
                except Exception as e:
                    self.after(0, lambda err=e: self._log(f"  SYNC Exception: {err}", color="red"))
                    time.sleep(5)
            else:
                time.sleep(1)

    def _start_lock_server(self):
        """Starts the Flask server to receive remote lock requests."""
        if not FLASK_AVAILABLE:
            self._log("  Flask not installed: pip install flask", color="orange")
            return
        
        t = threading.Thread(target=_run_flask, args=(_create_flask_app(),), daemon=True)
        t.start()
        self._log(f"  HTTP Server active on port {LOCK_SERVER_PORT}", color="blue")

    def on_remote_lock(self, cid):
        """Processes an incoming remote lock command.

        Args:
            cid (str): The ID of the cabinet to lock.
        """
        self.is_locked = True
        self._log(f"  Remote lock received for '{cid}'!", color="orange")
        self._show_locked_banner()

    def _show_locked_banner(self):
        """Displays a banner indicating that the cabinet is remotely locked."""
        if hasattr(self, "_lock_banner"):
            self._lock_banner.pack(fill="x", padx=20, pady=(4, 0), before=self.card)
            return

        self._lock_banner = tk.Frame(self, bg=RED, pady=10)
        self._lock_banner.pack(fill="x", padx=20, pady=(4, 0), before=self.card)

        tk.Label(self._lock_banner, text="CABINET REMOTELY LOCKED",
                 font=("Courier", 10, "bold"), bg=RED, fg=WHITE).pack()
        
        tk.Button(self._lock_banner, text="Unlock (simulation)",
                  font=("Courier", 9), bg="#c62828", fg=WHITE, relief="flat",
                  cursor="hand2", padx=8, pady=4, command=self._unlock).pack(pady=(4, 0))

    def _unlock(self):
        """Unlocks the cabinet simulation manually."""
        self.is_locked = False
        if hasattr(self, "_lock_banner"):
            self._lock_banner.pack_forget()
        self._log("  Cabinet unlocked", color="green")

    def _build_ui(self):
        """Constructs the primary UI elements for the application."""
        # Header setup
        hdr = tk.Frame(self, bg=GREEN, padx=20, pady=14)
        hdr.pack(fill="x")
        tk.Label(hdr, text="  TAP Maintenance - Cabinet Simulator",
                 font=("Courier", 12, "bold"), bg=GREEN, fg=WHITE).pack(side="left")

        self.status_dot = tk.Label(hdr, text="o", font=("Courier", 14), bg=GREEN, fg=ORANGE)
        self.status_dot.pack(side="right")
        
        self.status_lbl = tk.Label(hdr, text="Verifying...", font=("Courier", 9), bg=GREEN, fg=WHITE)
        self.status_lbl.pack(side="right", padx=(0, 4))

        # Sub-header setup
        sub = tk.Frame(self, bg=DARK, pady=6)
        sub.pack(fill="x", padx=20)
        tk.Label(sub, text="Tools filtered by cabinet  |  HTTP Server :5000",
                 font=("Courier", 9), bg=DARK, fg="#888888").pack(anchor="w")

        # Main Card setup
        self.card = tk.Frame(self, bg=WHITE, padx=20, pady=16)
        self.card.pack(fill="x", padx=20, pady=(4, 8))

        # Cabinet selection
        self._lbl(self.card, "ARMARIO")
        self.cabinet_var = tk.StringVar()
        self.cabinet_cb = ttk.Combobox(self.card, textvariable=self.cabinet_var,
                                        state="readonly", font=("Courier", 10), width=52)
        self.cabinet_cb.pack(fill="x", pady=(4, 2))
        self.cabinet_cb.bind("<<ComboboxSelected>>", self._on_cabinet_change)

        self.cabinet_info = tk.Label(self.card, text="Select a cabinet...",
                                      font=("Courier", 8), bg=WHITE, fg="#aaaaaa")
        self.cabinet_info.pack(anchor="w", pady=(0, 10))

        # Technician selection
        self._lbl(self.card, "TECNICO")
        self.collaborator_var = tk.StringVar()
        self.collaborator_cb = ttk.Combobox(self.card, textvariable=self.collaborator_var,
                                             state="readonly", font=("Courier", 10), width=52)
        self.collaborator_cb.pack(fill="x", pady=(4, 14))

        # Event type selection
        self._lbl(self.card, "TIPO DE EVENTO")
        self.mode_var = tk.StringVar(value="OPEN")

        mf = tk.Frame(self.card, bg=WHITE)
        mf.pack(fill="x", pady=(4, 8))

        for val, label, color in [
            ("OPEN",  "OPEN      ->  POST /events/open", GREEN),
            ("CLOSE", "CLOSE     ->  POST /events/close  (checklist)", BLUE),
        ]:
            tk.Radiobutton(mf, text=label, variable=self.mode_var, value=val,
                           font=("Courier", 10), bg=WHITE, activebackground=WHITE,
                           fg=color, selectcolor=WHITE, cursor="hand2",
                           command=self._on_mode_change).pack(anchor="w", pady=2)

        # Tools section
        self.tools_outer = tk.Frame(self.card, bg=WHITE)
        self.tools_outer.pack(fill="x", pady=(4, 0))

        tools_hdr = tk.Frame(self.tools_outer, bg=WHITE)
        tools_hdr.pack(fill="x")
        self._lbl(tools_hdr, "CABINET TOOLS  (checked = present, unchecked = removed)")

        shortcuts = tk.Frame(tools_hdr, bg=WHITE)
        shortcuts.pack(side="right")
        tk.Button(shortcuts, text="All present", font=("Courier", 8), bg="#f0fbe6",
                  fg=GREEN_DARK, relief="flat", cursor="hand2", padx=6, pady=2,
                  command=lambda: self._set_all(True)).pack(side="left", padx=2)
        tk.Button(shortcuts, text="All removed", font=("Courier", 8), bg="#fff4eb",
                  fg="#c85a00", relief="flat", cursor="hand2", padx=6, pady=2,
                  command=lambda: self._set_all(False)).pack(side="left", padx=2)

        self.tools_frame = tk.Frame(self.tools_outer, bg=WHITE)
        self.tools_frame.pack(fill="x", pady=(4, 4))

        self.no_tools_lbl = tk.Label(self.tools_outer,
                                      text="(no tools allocated to this cabinet)",
                                      font=("Courier", 9), bg=WHITE, fg="#bbbbbb")
        
        self._toggle_tools_section()

        # Action Buttons
        bf = tk.Frame(self, bg=DARK)
        bf.pack(fill="x", padx=20, pady=6)
        
        tk.Button(bf, text="  Reload", font=("Courier", 9), bg="#2a3a1a", fg="#aaaaaa",
                  relief="flat", cursor="hand2", padx=10, pady=6,
                  command=self._load_data_from_api).pack(side="left")
        
        tk.Button(bf, text="  Sync HR", font=("Courier", 9), bg="#1a1a3e", fg="#aaaaff",
                  relief="flat", cursor="hand2", padx=10, pady=6,
                  command=self._sync_hr).pack(side="left", padx=(6, 0))
        
        tk.Button(bf, text="  SEND EVENT", font=("Courier", 11, "bold"),
                  bg=GREEN, fg=WHITE, relief="flat", cursor="hand2", padx=18, pady=8,
                  activebackground=GREEN_DARK, command=self._send_event).pack(side="right")

        # Logging Panel
        lh = tk.Frame(self, bg=DARK)
        lh.pack(fill="x", padx=20, pady=(10, 4))
        tk.Label(lh, text="EVENT LOG", font=("Courier", 9, "bold"), bg=DARK, fg="#aaaaaa").pack(side="left")
        tk.Button(lh, text="clear", font=("Courier", 8), bg=DARK, fg="#555",
                  relief="flat", cursor="hand2", command=self._clear_log).pack(side="right")

        lf = tk.Frame(self, bg="#0d1a05")
        lf.pack(fill="both", expand=True, padx=20, pady=(0, 16))

        self.log_text = tk.Text(lf, font=("Courier", 9), bg="#0d1a05", fg="#88cc44",
                                 relief="flat", state="disabled", wrap="word", padx=8, pady=6)
        sb = tk.Scrollbar(lf, command=self.log_text.yview, bg="#0d1a05", troughcolor="#0d1a05")
        self.log_text.configure(yscrollcommand=sb.set)
        
        sb.pack(side="right", fill="y")
        self.log_text.pack(fill="both", expand=True)

        self._log("System started.", color="grey")

        # Configure generic combobox styling
        style = ttk.Style()
        style.theme_use("clam")
        style.configure("TCombobox", fieldbackground=GREY, background=GREY, font=("Courier", 10))

    def _lbl(self, parent, text):
        """Creates and packs a bold label.

        Args:
            parent (tk.Widget): The parent container.
            text (str): The label content.
        """
        tk.Label(parent, text=text, font=("Courier", 9, "bold"), bg=WHITE, fg="#444").pack(anchor="w")

    def _on_mode_change(self):
        """Handles switching between OPEN and CLOSE modes."""
        self._toggle_tools_section()

    def _toggle_tools_section(self):
        """Toggles the visibility of the tools checklist section based on mode."""
        if self.mode_var.get() == "CLOSE":
            self.tools_outer.pack(fill="x", pady=(4, 0))
        else:
            self.tools_outer.pack_forget()

    def _set_all(self, value):
        """Updates all tool checkboxes.

        Args:
            value (bool): The boolean state to set all checkboxes to.
        """
        for v in self._tool_check_vars.values():
            v.set(value)

    def _on_cabinet_change(self, event=None):
        """Handles the selection of a different cabinet in the dropdown."""
        cid = self._selected_cabinet_id()
        if not cid:
            return

        self._log(f"  Loading tools for cabinet {cid}...", color="grey")
        self.cabinet_info.configure(text=f"Loading tools for {cid}...")
        threading.Thread(target=self._fetch_cabinet_tools, args=(cid,), daemon=True).start()

    def _selected_cabinet_id(self):
        """Extracts the ID of the currently selected cabinet.

        Returns:
            str: The cabinet ID, or None if no selection exists.
        """
        val = self.cabinet_var.get()
        if not val:
            return None
        return val.split("—")[0].strip()

    def _fetch_cabinet_tools(self, cid):
        """Fetches the inventory tools for a specified cabinet from the API.

        Args:
            cid (str): The cabinet ID.
        """
        url = f"{API_CABINETS}/{cid}/tools"
        try:
            r = requests.get(url, timeout=3, headers=self._hmac_get_headers())
            r.raise_for_status()
            tools = r.json()
            self.after(0, lambda: self._update_tools_ui(cid, tools, True))
        except Exception as e:
            tools = MOCK_CABINET_TOOLS.get(cid, [])
            self.after(0, lambda: self._update_tools_ui(cid, tools, False))
            self.after(0, lambda err=e: self._log(f"  /cabinets/{cid}/tools mock ({err})", color="orange"))

    def _update_tools_ui(self, cid, tools, from_api):
        """Updates the tools inventory interface for the selected cabinet.

        Args:
            cid (str): The cabinet ID.
            tools (list): List of tool dictionary items.
            from_api (bool): Indicates if the tools were successfully fetched via API.
        """
        self.current_tools = tools
        src = "API" if from_api else "mock"
        
        self._log(f"  {len(tools)} tool(s) for cabinet {cid}  ({src})", color="green")
        self.cabinet_info.configure(
            text=f"{len(tools)} tool(s) allocated  |  change to CLOSE to see the checklist"
        )
        self._rebuild_checkboxes()

    def _rebuild_checkboxes(self):
        """Destroys and recreates the checkboxes representing tool presence."""
        for w in self.tools_frame.winfo_children():
            w.destroy()
        
        self._tool_check_vars.clear()

        if not self.current_tools:
            self.no_tools_lbl.pack(anchor="w", pady=4)
            return

        self.no_tools_lbl.pack_forget()

        for tool in self.current_tools:
            tid    = tool["id"]
            status = tool.get("currentStatus", "IN_CABINET")
            # Default checkbox state based on tool status
            default = (status != "IN_USE")
            
            var = tk.BooleanVar(value=default)
            self._tool_check_vars[tid] = var

            row = tk.Frame(self.tools_frame, bg=WHITE)
            row.pack(fill="x", pady=2)

            tk.Checkbutton(row, variable=var, bg=WHITE, activebackground=WHITE,
                           cursor="hand2", relief="flat").pack(side="left")

            tk.Label(row, text=tool.get("description", tid),
                     font=("Courier", 9, "bold"), bg=WHITE, fg="#1a1a1a",
                     width=28, anchor="w").pack(side="left")

            # Status color mapping
            sc = {"IN_CABINET": "#3a8a0e", "IN_USE": "#c85a00", "MISSING": "#b81b1b"}.get(status, "#888")
            sl = {"IN_CABINET": "[in cabinet]", "IN_USE": "[IN USE]", "MISSING": "[MISSING]"}.get(status, f"[{status}]")
            
            tk.Label(row, text=f"{sl}  {tid}", font=("Courier", 8), bg=WHITE, fg=sc).pack(side="left")

    def _log(self, msg, color="green"):
        """Outputs a timestamped message into the UI event log.

        Args:
            msg (str): The text message to append to the log.
            color (str, optional): The semantic color label. Defaults to "green".
        """
        ts   = datetime.now().strftime("%H:%M:%S")
        line = f"[{ts}]  {msg}\n"
        
        cmap = {"green":"#88cc44","red":"#ff5555","orange":"#F97316","grey":"#666666","blue":"#55aaff"}
        fg   = cmap.get(color, "#88cc44")

        self.log_text.configure(state="normal")
        self.log_text.insert("end", line)

        # Highlight newly added line
        n = int(self.log_text.index("end-1c").split(".")[0])
        self.log_text.tag_add(f"c{n}", f"{n-1}.0", f"{n}.0")
        self.log_text.tag_configure(f"c{n}", foreground=fg)

        self.log_text.configure(state="disabled")
        self.log_text.see("end")

    def _clear_log(self):
        """Clears the entire UI event log."""
        self.log_text.configure(state="normal")
        self.log_text.delete("1.0", "end")
        self.log_text.configure(state="disabled")

    def _load_data_from_api(self):
        """Initializes global data loading from the remote API in a background thread."""
        self._log("Loading data...", color="grey")
        threading.Thread(target=self._fetch_global, daemon=True).start()

    def _fetch_global(self):
        """Fetches collaborators and cabinets from the API, updating the UI safely."""
        all_ok = True

        try:
            r = requests.get(API_COLLABORATORS, timeout=3, headers=self._hmac_get_headers())
            r.raise_for_status()
            self.collaborators = r.json()
            self._log(f"  {len(self.collaborators)} technicians", color="green")
        except Exception as e:
            self.collaborators = MOCK_EMPLOYEES
            self._log(f"  /employees mock ({e})", color="orange")
            all_ok = False

        try:
            r = requests.get(API_CABINETS, timeout=3, headers=self._hmac_get_headers())
            r.raise_for_status()
            self.cabinets = r.json()
            self._log(f"  {len(self.cabinets)} cabinets", color="green")
        except Exception as e:
            self.cabinets = MOCK_CABINETS
            self._log(f"  /cabinets mock ({e})", color="orange")
            all_ok = False

        self._api_ok = all_ok
        self.after(0, self._refresh_combos)
        self.after(0, lambda: self._set_status(all_ok))

    def _set_status(self, online):
        """Updates the top-right status indicator.

        Args:
            online (bool): True if API is fully connected, False otherwise.
        """
        self.status_dot.configure(fg=GREEN_LIGHT if online else ORANGE)
        self.status_lbl.configure(text="API online" if online else "mock mode")

    def _refresh_combos(self):
        """Re-populates UI dropdown choices from loaded data states."""
        cab_opts = [
            f"{c['id']}  —  {c.get('location','?')}  [{c.get('networkStatus','?')}]"
            for c in self.cabinets
        ]
        self.cabinet_cb["values"] = cab_opts
        if cab_opts:
            self.cabinet_cb.current(0)
            self._on_cabinet_change()

        col_opts = [
            f"{c['id']}  —  {c.get('firstName','')} {c.get('lastName','')}  ({c.get('role','?')})"
            for c in self.collaborators
        ]
        self.collaborator_cb["values"] = col_opts
        if col_opts:
            self.collaborator_cb.current(0)

    def _sync_hr(self):
        """Initiates HR synchronization manually in a background thread."""
        self._log("Syncing HR...", color="blue")
        threading.Thread(target=self._do_hr_sync, daemon=True).start()

    def _do_hr_sync(self):
        """Fetches HR data from endpoint and creates missing employees locally."""
        try:
            r = requests.get(HR_SYNC_URL, timeout=3, headers=self._hmac_get_headers())
            r.raise_for_status()
            hr = r.json()
        except Exception as e:
            hr = MOCK_EMPLOYEES
            self.after(0, lambda err=e: self._log(f"  RH mock ({err})", color="orange"))

        try:
            existing = {c["id"] for c in requests.get(API_COLLABORATORS, timeout=3, headers=self._hmac_get_headers()).json()}
        except Exception:
            existing = {c["id"] for c in self.collaborators}

        added = 0
        for p in hr:
            if p["id"] not in existing:
                try:
                    # Compact serialization for accurate HMAC
                    body_str = json.dumps({
                        "id": p["id"], "firstName": p["firstName"],
                        "lastName": p["lastName"], "role": p.get("role", "TECHNICIAN"),
                        "suspended": False,
                    }, separators=(',', ':'))
                    
                    rr = requests.post(API_COLLABORATORS, data=body_str, timeout=3, headers=self._hmac_get_headers(body_str))
                    if rr.status_code in (200, 201):
                        added += 1
                except Exception:
                    pass

        self.after(0, lambda: self._log(f"  HR sync: {added} new technicians", color="green"))
        self.after(0, self._load_data_from_api)

    def _send_event(self):
        """Handles dispatch logic for OPEN/CLOSE cabinet interactions."""
        if self.is_locked:
            messagebox.showwarning("Locked", "Cabinet remotely locked.")
            return

        if not self.cabinet_var.get():
            messagebox.showwarning("Missing field", "Select a cabinet.")
            return

        if not self.collaborator_var.get():
            messagebox.showwarning("Missing field", "Select a technician.")
            return

        cid = self._selected_cabinet_id()
        uid = self.collaborator_var.get().split("—")[0].strip()

        if self.mode_var.get() == "OPEN":
            self._send_open(cid, uid)
        else:
            self._send_close(cid, uid)

    def _send_open(self, cid, uid):
        """Dispatches a cabinet OPEN event locally to the sync queue.

        Args:
            cid (str): The cabinet ID.
            uid (str): The technician's employee ID.
        """
        url     = f"{API_CABINETS}/{cid}/events/open"
        payload = {"employeeId": uid}

        self._log(f"-> Attempting to send OPEN", color="blue")
        self._push_to_queue({
            "url": url,
            "payload": payload,
            "refresh_cid": None,
            "timestamp": datetime.now().isoformat()
        })

    def _send_close(self, cid, uid):
        """Dispatches a cabinet CLOSE event with tools checklist to the sync queue.

        Args:
            cid (str): The cabinet ID.
            uid (str): The technician's employee ID.
        """
        if not self._tool_check_vars:
            messagebox.showwarning("No tools",
                "No tools loaded.\nSelect the cabinet and wait.")
            return

        tools_list = [{"toolId": tid, "present": var.get()}
                      for tid, var in self._tool_check_vars.items()]

        url     = f"{API_CABINETS}/{cid}/events/close"
        payload = {"employeeId": uid, "tools": tools_list}

        presentes  = sum(1 for t in tools_list if t["present"])
        levantadas = len(tools_list) - presentes

        self._log(f"-> Attempting to send CLOSE", color="blue")
        self._log(f"   technician: {uid}", color="grey")
        self._log(f"   {presentes} present(s)  /  {levantadas} removed(s)", color="grey")

        for t in tools_list:
            self._log(f"      {'[P]' if t['present'] else '[R]'} {t['toolId']}", color="grey")

        self._push_to_queue({
            "url": url,
            "payload": payload,
            "refresh_cid": cid,
            "timestamp": datetime.now().isoformat()
        })


if __name__ == "__main__":
    app = CabinetSimulator()
    app.mainloop()
