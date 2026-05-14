"""
TAP Maintenance — Simulador de Armário Inteligente
Componente 4 — LEIM-STC-SM-Projeto-18  |  Checkpoint 5

Fluxo de teste completo com suporte HMAC-SHA256:
  1. Seleciona armário  →  carrega ferramentas DESSE armário via GET /cabinets/{id}/tools (autenticado por HMAC)
  2. Seleciona técnico
  3. Envia evento OPEN   →  POST /cabinets/{id}/events/open (autenticado por HMAC)
  4. Muda para CLOSE, desmarca ferramentas levantadas
  5. Envia evento CLOSE  →  POST /cabinets/{id}/events/close (payload completo do armário, autenticado por HMAC)
  6. Dashboard React atualiza status das ferramentas

Dependências:
    pip install requests flask
"""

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

try:
    # pyrefly: ignore [missing-import]
    from flask import Flask, request as flask_request, jsonify
    FLASK_AVAILABLE = True
except ImportError:
    FLASK_AVAILABLE = False

# ─── CONFIGURAÇÃO E SEGURANÇA ────────────────────────────────────────────────

API_BASE          = os.environ.get("BACKEND_URL", "http://localhost:8080")
API_COLLABORATORS = f"{API_BASE}/employees"
API_CABINETS      = f"{API_BASE}/cabinets"
LOCK_SERVER_PORT  = 5000
HR_SYNC_URL       = f"{API_BASE}/employees"

def _load_hmac_secret() -> str:
    secret = os.getenv("HMAC_SECRET", "4B6C9D2E1F3A5B7C9D0E2F4A6B8C0D1E3F5A7B9C1D3E5F7A9B1C3D5E7F9A1C3E")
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

# ─── MOCK DATA ───────────────────────────────────────────────────────────────

MOCK_COLLABORATORS = [
    {"id": "T001", "firstName": "Ana",    "lastName": "Silva",    "role": "TECHNICIAN"},
    {"id": "T002", "firstName": "Bruno",  "lastName": "Costa",    "role": "TECHNICIAN"},
    {"id": "T003", "firstName": "Diana",  "lastName": "Ferreira", "role": "TECHNICIAN"},
    {"id": "A001", "firstName": "Carlos", "lastName": "Melo",     "role": "ADMIN"},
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

MOCK_HR_COLLABORATORS = [
    {"id": "T001", "firstName": "Ana",    "lastName": "Silva",    "role": "TECHNICIAN"},
    {"id": "T002", "firstName": "Bruno",  "lastName": "Costa",    "role": "TECHNICIAN"},
    {"id": "T003", "firstName": "Diana",  "lastName": "Ferreira", "role": "TECHNICIAN"},
    {"id": "A001", "firstName": "Carlos", "lastName": "Melo",     "role": "ADMIN"},
    {"id": "A002", "firstName": "Filipa", "lastName": "Nunes",    "role": "ADMIN"},
]

# ─── FLASK ───────────────────────────────────────────────────────────────────

_simulator_app = None

def _create_flask_app():
    app = Flask(__name__)

    @app.route("/lock", methods=["PUT"])
    def remote_lock():
        data = flask_request.get_json(silent=True) or {}
        cid = data.get("cabinetId", "?")
        if _simulator_app:
            _simulator_app.after(0, lambda: _simulator_app.on_remote_lock(cid))
        return jsonify({"status": "locked", "cabinetId": cid}), 200

    @app.route("/status", methods=["GET"])
    def status():
        locked = _simulator_app.is_locked if _simulator_app else False
        return jsonify({"locked": locked, "port": LOCK_SERVER_PORT}), 200

    return app

def _run_flask(app):
    import logging
    logging.getLogger("werkzeug").setLevel(logging.ERROR)
    app.run(host="0.0.0.0", port=LOCK_SERVER_PORT, threaded=True)

# ─── JANELA PRINCIPAL E LÓGICA DE SIMULAÇÃO ──────────────────────────────────

class CabinetSimulator(tk.Tk):
    def __init__(self):
        super().__init__()
        global _simulator_app
        _simulator_app = self

        self.title("TAP — Simulador de Armario")
        self.geometry("620x920")
        self.resizable(False, False)
        self.configure(bg=DARK)

        self.collaborators    = []
        self.cabinets         = []
        self.current_tools    = []
        self.is_locked        = False
        self._tool_check_vars = {}

        self.event_queue = self._load_queue()

        self._build_ui()
        self._start_lock_server()
        self._start_background_tasks()
        self._load_data_from_api()

    # --- FUNÇÕES DE SEGURANÇA HMAC ---
    def _generate_hmac(self, timestamp: str, nonce: str, body: str) -> str:
        data = f"{timestamp}{nonce}{body}"
        signature = hmac.new(
            HMAC_SECRET.encode("utf-8"),
            data.encode("utf-8"),
            hashlib.sha256
        ).digest()
        return base64.b64encode(signature).decode("utf-8")

    def _hmac_get_headers(self, body: str = "") -> dict:
        timestamp = str(int(time.time() * 1000))
        nonce = str(uuid.uuid4())
        signature = self._generate_hmac(timestamp, nonce, body)
        return {
            "Content-Type": "application/json",
            "X-STC-Signature": signature,
            "X-STC-Timestamp": timestamp,
            "X-STC-Nonce": nonce,
        }

    # --- STORE-AND-FORWARD & HEARTBEAT ---
    def _load_queue(self):
        if os.path.exists("local_queue.json"):
            try:
                with open("local_queue.json", "r") as f:
                    return json.load(f)
            except Exception:
                return []
        return []

    def _save_queue(self):
        try:
            with open("local_queue.json", "w") as f:
                json.dump(self.event_queue, f)
        except Exception as e:
            self.after(0, lambda: self._log(f"Erro a guardar queue: {e}", color="red"))

    def _push_to_queue(self, event_dict):
        self.event_queue.append(event_dict)
        self._save_queue()
        self._log(f"  [OFFLINE] Evento retido localmente (Queue: {len(self.event_queue)})", color="orange")

    def _start_background_tasks(self):
        threading.Thread(target=self._heartbeat_loop, daemon=True).start()
        threading.Thread(target=self._sync_loop, daemon=True).start()

    def _heartbeat_loop(self):
        while True:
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
        while True:
            if self.event_queue:
                event = self.event_queue[0]
                try:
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
                        self.after(0, lambda code=r.status_code: self._log(f"  SYNC ERRO HTTP {code}", color="red"))
                        time.sleep(5)
                except requests.exceptions.ConnectionError:
                    time.sleep(5)
                except Exception as e:
                    self.after(0, lambda err=e: self._log(f"  SYNC Exception: {err}", color="red"))
                    time.sleep(5)
            else:
                time.sleep(1)

    # ─── FLASK ───────────────────────────────────────────────────────────────

    def _start_lock_server(self):
        if not FLASK_AVAILABLE:
            self._log("  Flask nao instalado: pip install flask", color="orange")
            return
        t = threading.Thread(target=_run_flask, args=(_create_flask_app(),), daemon=True)
        t.start()
        self._log(f"  Servidor HTTP ativo na porta {LOCK_SERVER_PORT}", color="blue")

    def on_remote_lock(self, cid):
        self.is_locked = True
        self._log(f"  Trancagem remota recebida para '{cid}'!", color="orange")
        self._show_locked_banner()

    def _show_locked_banner(self):
        if hasattr(self, "_lock_banner"):
            self._lock_banner.pack(fill="x", padx=20, pady=(4, 0), before=self.card)
            return
        self._lock_banner = tk.Frame(self, bg=RED, pady=10)
        self._lock_banner.pack(fill="x", padx=20, pady=(4, 0), before=self.card)
        tk.Label(self._lock_banner, text="ARMARIO TRANCADO REMOTAMENTE",
                 font=("Courier", 10, "bold"), bg=RED, fg=WHITE).pack()
        tk.Button(self._lock_banner, text="Desbloquear (simulacao)",
                  font=("Courier", 9), bg="#c62828", fg=WHITE, relief="flat",
                  cursor="hand2", padx=8, pady=4, command=self._unlock).pack(pady=(4, 0))

    def _unlock(self):
        self.is_locked = False
        if hasattr(self, "_lock_banner"):
            self._lock_banner.pack_forget()
        self._log("  Armario desbloqueado", color="green")

    # ─── UI ──────────────────────────────────────────────────────────────────

    def _build_ui(self):
        # Header
        hdr = tk.Frame(self, bg=GREEN, padx=20, pady=14)
        hdr.pack(fill="x")
        tk.Label(hdr, text="  TAP Maintenance - Simulador de Armario",
                 font=("Courier", 12, "bold"), bg=GREEN, fg=WHITE).pack(side="left")
        self.status_dot = tk.Label(hdr, text="o", font=("Courier", 14), bg=GREEN, fg=ORANGE)
        self.status_dot.pack(side="right")
        self.status_lbl = tk.Label(hdr, text="A verificar...", font=("Courier", 9), bg=GREEN, fg=WHITE)
        self.status_lbl.pack(side="right", padx=(0, 4))

        # Sub
        sub = tk.Frame(self, bg=DARK, pady=6)
        sub.pack(fill="x", padx=20)
        tk.Label(sub, text="Ferramentas filtradas por armario  |  Servidor HTTP :5000",
                 font=("Courier", 9), bg=DARK, fg="#888888").pack(anchor="w")

        # Card principal
        self.card = tk.Frame(self, bg=WHITE, padx=20, pady=16)
        self.card.pack(fill="x", padx=20, pady=(4, 8))

        # Armario
        self._lbl(self.card, "ARMARIO")
        self.cabinet_var = tk.StringVar()
        self.cabinet_cb = ttk.Combobox(self.card, textvariable=self.cabinet_var,
                                        state="readonly", font=("Courier", 10), width=52)
        self.cabinet_cb.pack(fill="x", pady=(4, 2))
        self.cabinet_cb.bind("<<ComboboxSelected>>", self._on_cabinet_change)

        self.cabinet_info = tk.Label(self.card, text="Seleciona um armario...",
                                      font=("Courier", 8), bg=WHITE, fg="#aaaaaa")
        self.cabinet_info.pack(anchor="w", pady=(0, 10))

        # Tecnico
        self._lbl(self.card, "TECNICO")
        self.collaborator_var = tk.StringVar()
        self.collaborator_cb = ttk.Combobox(self.card, textvariable=self.collaborator_var,
                                             state="readonly", font=("Courier", 10), width=52)
        self.collaborator_cb.pack(fill="x", pady=(4, 14))

        # Tipo de evento
        self._lbl(self.card, "TIPO DE EVENTO")
        self.mode_var = tk.StringVar(value="OPEN")
        mf = tk.Frame(self.card, bg=WHITE)
        mf.pack(fill="x", pady=(4, 8))
        for val, label, color in [
            ("OPEN",  "ABERTURA  ->  POST /events/open", GREEN),
            ("CLOSE", "FECHO     ->  POST /events/close  (checklist)", BLUE),
        ]:
            tk.Radiobutton(mf, text=label, variable=self.mode_var, value=val,
                           font=("Courier", 10), bg=WHITE, activebackground=WHITE,
                           fg=color, selectcolor=WHITE, cursor="hand2",
                           command=self._on_mode_change).pack(anchor="w", pady=2)

        # Checklist
        self.tools_outer = tk.Frame(self.card, bg=WHITE)
        self.tools_outer.pack(fill="x", pady=(4, 0))

        tools_hdr = tk.Frame(self.tools_outer, bg=WHITE)
        tools_hdr.pack(fill="x")
        self._lbl(tools_hdr, "FERRAMENTAS DO ARMARIO  (marcar = presente, desmarcar = levantada)")
        shortcuts = tk.Frame(tools_hdr, bg=WHITE)
        shortcuts.pack(side="right")
        tk.Button(shortcuts, text="Todas presentes", font=("Courier", 8), bg="#f0fbe6",
                  fg=GREEN_DARK, relief="flat", cursor="hand2", padx=6, pady=2,
                  command=lambda: self._set_all(True)).pack(side="left", padx=2)
        tk.Button(shortcuts, text="Todas levantadas", font=("Courier", 8), bg="#fff4eb",
                  fg="#c85a00", relief="flat", cursor="hand2", padx=6, pady=2,
                  command=lambda: self._set_all(False)).pack(side="left", padx=2)

        self.tools_frame = tk.Frame(self.tools_outer, bg=WHITE)
        self.tools_frame.pack(fill="x", pady=(4, 4))

        self.no_tools_lbl = tk.Label(self.tools_outer,
                                      text="(sem ferramentas alocadas a este armario)",
                                      font=("Courier", 9), bg=WHITE, fg="#bbbbbb")

        self._toggle_tools_section()

        # Botoes
        bf = tk.Frame(self, bg=DARK)
        bf.pack(fill="x", padx=20, pady=6)
        tk.Button(bf, text="  Recarregar", font=("Courier", 9), bg="#2a3a1a", fg="#aaaaaa",
                  relief="flat", cursor="hand2", padx=10, pady=6,
                  command=self._load_data_from_api).pack(side="left")
        tk.Button(bf, text="  Sincronizar RH", font=("Courier", 9), bg="#1a1a3e", fg="#aaaaff",
                  relief="flat", cursor="hand2", padx=10, pady=6,
                  command=self._sync_hr).pack(side="left", padx=(6, 0))
        tk.Button(bf, text="  ENVIAR EVENTO", font=("Courier", 11, "bold"),
                  bg=GREEN, fg=WHITE, relief="flat", cursor="hand2", padx=18, pady=8,
                  activebackground=GREEN_DARK, command=self._send_event).pack(side="right")

        # Log
        lh = tk.Frame(self, bg=DARK)
        lh.pack(fill="x", padx=20, pady=(10, 4))
        tk.Label(lh, text="LOG DE EVENTOS", font=("Courier", 9, "bold"), bg=DARK, fg="#aaaaaa").pack(side="left")
        tk.Button(lh, text="limpar", font=("Courier", 8), bg=DARK, fg="#555",
                  relief="flat", cursor="hand2", command=self._clear_log).pack(side="right")

        lf = tk.Frame(self, bg="#0d1a05")
        lf.pack(fill="both", expand=True, padx=20, pady=(0, 16))
        self.log_text = tk.Text(lf, font=("Courier", 9), bg="#0d1a05", fg="#88cc44",
                                 relief="flat", state="disabled", wrap="word", padx=8, pady=6)
        sb = tk.Scrollbar(lf, command=self.log_text.yview, bg="#0d1a05", troughcolor="#0d1a05")
        self.log_text.configure(yscrollcommand=sb.set)
        sb.pack(side="right", fill="y")
        self.log_text.pack(fill="both", expand=True)

        self._log("Sistema iniciado.", color="grey")

        style = ttk.Style()
        style.theme_use("clam")
        style.configure("TCombobox", fieldbackground=GREY, background=GREY, font=("Courier", 10))

    def _lbl(self, parent, text):
        tk.Label(parent, text=text, font=("Courier", 9, "bold"), bg=WHITE, fg="#444").pack(anchor="w")

    def _on_mode_change(self):
        self._toggle_tools_section()

    def _toggle_tools_section(self):
        if self.mode_var.get() == "CLOSE":
            self.tools_outer.pack(fill="x", pady=(4, 0))
        else:
            self.tools_outer.pack_forget()

    def _set_all(self, value):
        for v in self._tool_check_vars.values():
            v.set(value)

    # ─── MUDANÇA DE ARMÁRIO ──────────────────────────────────────────────────

    def _on_cabinet_change(self, event=None):
        cid = self._selected_cabinet_id()
        if not cid:
            return
        self._log(f"  A carregar ferramentas do armario {cid}...", color="grey")
        self.cabinet_info.configure(text=f"A carregar ferramentas de {cid}...")
        threading.Thread(target=self._fetch_cabinet_tools, args=(cid,), daemon=True).start()

    def _selected_cabinet_id(self):
        val = self.cabinet_var.get()
        if not val:
            return None
        return val.split("—")[0].strip()

    def _fetch_cabinet_tools(self, cid):
        url = f"{API_CABINETS}/{cid}/tools"
        try:
            r = requests.get(url, timeout=3, headers=self._hmac_get_headers())
            r.raise_for_status()
            tools = r.json()
            self.after(0, lambda: self._update_tools_ui(cid, tools, True))
        except Exception as e:
            tools = MOCK_CABINET_TOOLS.get(cid, [])
            self.after(0, lambda: self._update_tools_ui(cid, tools, False))
            self.after(0, lambda: self._log(f"  /cabinets/{cid}/tools mock ({e})", color="orange"))

    def _update_tools_ui(self, cid, tools, from_api):
        self.current_tools = tools
        src = "API" if from_api else "mock"
        self._log(f"  {len(tools)} ferramenta(s) para armario {cid}  ({src})", color="green")
        self.cabinet_info.configure(
            text=f"{len(tools)} ferramenta(s) alocada(s)  |  muda para FECHO para ver a checklist"
        )
        self._rebuild_checkboxes()

    def _rebuild_checkboxes(self):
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

            sc = {"IN_CABINET": "#3a8a0e", "IN_USE": "#c85a00", "MISSING": "#b81b1b"}.get(status, "#888")
            sl = {"IN_CABINET": "[no armario]", "IN_USE": "[EM USO]", "MISSING": "[DESAPARECIDA]"}.get(status, f"[{status}]")
            tk.Label(row, text=f"{sl}  {tid}", font=("Courier", 8), bg=WHITE, fg=sc).pack(side="left")

    # ─── LOG ─────────────────────────────────────────────────────────────────

    def _log(self, msg, color="green"):
        ts   = datetime.now().strftime("%H:%M:%S")
        line = f"[{ts}]  {msg}\n"
        cmap = {"green":"#88cc44","red":"#ff5555","orange":"#F97316","grey":"#666666","blue":"#55aaff"}
        fg   = cmap.get(color, "#88cc44")
        self.log_text.configure(state="normal")
        self.log_text.insert("end", line)
        n = int(self.log_text.index("end-1c").split(".")[0])
        self.log_text.tag_add(f"c{n}", f"{n-1}.0", f"{n}.0")
        self.log_text.tag_configure(f"c{n}", foreground=fg)
        self.log_text.configure(state="disabled")
        self.log_text.see("end")

    def _clear_log(self):
        self.log_text.configure(state="normal")
        self.log_text.delete("1.0", "end")
        self.log_text.configure(state="disabled")

    # ─── CARREGAR DADOS ──────────────────────────────────────────────────────

    def _load_data_from_api(self):
        self._log("A carregar dados...", color="grey")
        threading.Thread(target=self._fetch_global, daemon=True).start()

    def _fetch_global(self):
        all_ok = True

        try:
            r = requests.get(API_COLLABORATORS, timeout=3, headers=self._hmac_get_headers())
            r.raise_for_status()
            self.collaborators = r.json()
            self._log(f"  {len(self.collaborators)} colaboradores", color="green")
        except Exception as e:
            self.collaborators = MOCK_COLLABORATORS
            self._log(f"  /employees mock ({e})", color="orange")
            all_ok = False

        try:
            r = requests.get(API_CABINETS, timeout=3, headers=self._hmac_get_headers())
            r.raise_for_status()
            self.cabinets = r.json()
            self._log(f"  {len(self.cabinets)} armarios", color="green")
        except Exception as e:
            self.cabinets = MOCK_CABINETS
            self._log(f"  /cabinets mock ({e})", color="orange")
            all_ok = False

        self.after(0, self._refresh_combos)
        self.after(0, lambda: self._set_status(all_ok))

    def _set_status(self, online):
        self.status_dot.configure(fg=GREEN_LIGHT if online else ORANGE)
        self.status_lbl.configure(text="API online" if online else "modo mock")

    def _refresh_combos(self):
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

    # ─── SYNC RH ─────────────────────────────────────────────────────────────

    def _sync_hr(self):
        self._log("A sincronizar RH...", color="blue")
        threading.Thread(target=self._do_hr_sync, daemon=True).start()

    def _do_hr_sync(self):
        try:
            r = requests.get(HR_SYNC_URL, timeout=3, headers=self._hmac_get_headers())
            r.raise_for_status()
            hr = r.json()
        except Exception as e:
            hr = MOCK_HR_COLLABORATORS
            self.after(0, lambda: self._log(f"  RH mock ({e})", color="orange"))

        try:
            existing = {c["id"] for c in requests.get(API_COLLABORATORS, timeout=3, headers=self._hmac_get_headers()).json()}
        except Exception:
            existing = {c["id"] for c in self.collaborators}

        added = 0
        for p in hr:
            if p["id"] not in existing:
                try:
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

        self.after(0, lambda: self._log(f"  RH sync: {added} novos colaboradores", color="green"))
        self.after(0, self._load_data_from_api)

    # ─── ENVIAR EVENTO ───────────────────────────────────────────────────────

    def _send_event(self):
        if self.is_locked:
            messagebox.showwarning("Trancado", "Armario trancado remotamente.")
            return
        if not self.cabinet_var.get():
            messagebox.showwarning("Campo em falta", "Seleciona um armario.")
            return
        if not self.collaborator_var.get():
            messagebox.showwarning("Campo em falta", "Seleciona um tecnico.")
            return

        cid = self._selected_cabinet_id()
        uid = self.collaborator_var.get().split("—")[0].strip()

        if self.mode_var.get() == "OPEN":
            self._send_open(cid, uid)
        else:
            self._send_close(cid, uid)

    def _send_open(self, cid, uid):
        url     = f"{API_CABINETS}/{cid}/events/open"
        payload = {"employeeId": uid}
        self._log(f"-> A tentar enviar OPEN", color="blue")
        self._push_to_queue({
            "url": url,
            "payload": payload,
            "refresh_cid": None,
            "timestamp": datetime.now().isoformat()
        })

    def _send_close(self, cid, uid):
        if not self._tool_check_vars:
            messagebox.showwarning("Sem ferramentas",
                "Nao ha ferramentas carregadas.\nSeleciona o armario e aguarda.")
            return

        tools_list = [{"toolId": tid, "present": var.get()}
                      for tid, var in self._tool_check_vars.items()]

        url     = f"{API_CABINETS}/{cid}/events/close"
        payload = {"employeeId": uid, "tools": tools_list}

        presentes  = sum(1 for t in tools_list if t["present"])
        levantadas = len(tools_list) - presentes

        self._log(f"-> A tentar enviar CLOSE", color="blue")
        self._log(f"   tecnico: {uid}", color="grey")
        self._log(f"   {presentes} presente(s)  /  {levantadas} levantada(s)", color="grey")
        for t in tools_list:
            self._log(f"      {'[P]' if t['present'] else '[L]'} {t['toolId']}", color="grey")

        self._push_to_queue({
            "url": url,
            "payload": payload,
            "refresh_cid": cid,
            "timestamp": datetime.now().isoformat()
        })


# ─── ENTRY POINT ─────────────────────────────────────────────────────────────

if __name__ == "__main__":
    app = CabinetSimulator()
    app.mainloop()