"""
TAP Maintenance — Simulador de Armário Inteligente
Componente 4 — LEIM-STC-SM-Projeto-18

Simula o hardware do armário: comunica com o Spring Boot
tal como o Raspberry Pi faria na instalação real.

Endpoints usados:
  GET  /collaborators              — carrega técnicos
  GET  /tools                      — carrega ferramentas
  GET  /cabinets                   — carrega armários
  POST /cabinets/{id}/events/open  — body: { collaboratorId }
  POST /cabinets/{id}/events/close — body: { collaboratorId, tools:[{toolId, present}] }

Dependências:
    pip install requests

Correr:
    python cabinet_simulator.py
"""

import tkinter as tk
from tkinter import ttk, messagebox
import requests
import json
from datetime import datetime
import threading

# ─── CONFIGURAÇÃO ────────────────────────────────────────────────────────────

API_BASE         = "http://localhost:8080"
API_COLLABORATORS = f"{API_BASE}/collaborators"
API_TOOLS        = f"{API_BASE}/tools"
API_CABINETS     = f"{API_BASE}/cabinets"

# Cores TAP
GREEN       = "#6DC02E"
GREEN_DARK  = "#4a8a1e"
GREEN_LIGHT = "#e8f5d9"
DARK        = "#1a2e0a"
GREY        = "#f4f4f4"
WHITE       = "#ffffff"
RED         = "#e53935"
ORANGE      = "#F97316"
BLUE        = "#1565C0"

# ─── DADOS MOCK (usados quando API está offline) ──────────────────────────────

MOCK_COLLABORATORS = [
    {"id": "T001", "firstName": "Ana",    "lastName": "Silva",  "role": "TECHNICIAN"},
    {"id": "T002", "firstName": "Bruno",  "lastName": "Costa",  "role": "TECHNICIAN"},
    {"id": "S001", "firstName": "Carlos", "lastName": "Melo",   "role": "SUPERVISOR"},
]

MOCK_TOOLS = [
    {"id": "TOOL-001", "description": "Chave de Roquete",  "currentStatus": "IN_CABINET"},
    {"id": "TOOL-002", "description": "Torquímetro",       "currentStatus": "IN_CABINET"},
    {"id": "TOOL-003", "description": "Multímetro",        "currentStatus": "IN_USE"},
    {"id": "TOOL-004", "description": "Berbequim",         "currentStatus": "IN_CABINET"},
    {"id": "TOOL-005", "description": "Alicate de Corte",  "currentStatus": "IN_CABINET"},
]

MOCK_CABINETS = [
    {"id": "A1", "location": "Hangar 1", "networkStatus": "ONLINE"},
    {"id": "A2", "location": "Hangar 1", "networkStatus": "ONLINE"},
    {"id": "B1", "location": "Hangar 2", "networkStatus": "OFFLINE"},
]

# ─── JANELA PRINCIPAL ─────────────────────────────────────────────────────────

class CabinetSimulator(tk.Tk):
    def __init__(self):
        super().__init__()

        self.title("TAP — Simulador de Armário")
        self.geometry("560x780")
        self.resizable(False, False)
        self.configure(bg=DARK)

        try:
            self.iconphoto(True, tk.PhotoImage(file="tap-icon.png"))
        except Exception:
            pass

        # Estado (listas de dicts vindos do backend)
        self.collaborators = []
        self.tools         = []
        self.cabinets      = []

        # Checkboxes de ferramentas (modo fecho)
        self._tool_check_vars = {}   # tool_id -> BooleanVar (True = presente no armário)
        self._tool_check_frame = None

        self._build_ui()
        self._load_data_from_api()

    # ─── UI ──────────────────────────────────────────────────────────────────

    def _build_ui(self):
        # ── Header ──
        header = tk.Frame(self, bg=GREEN, padx=20, pady=14)
        header.pack(fill="x")

        tk.Label(
            header, text="✈  TAP Maintenance",
            font=("Mulish", 15, "bold"), bg=GREEN, fg=WHITE
        ).pack(side="left")

        self.status_dot = tk.Label(
            header, text="●", font=("Mulish", 18), bg=GREEN, fg=ORANGE
        )
        self.status_dot.pack(side="right")
        self.status_lbl = tk.Label(
            header, text="A verificar...", font=("Mulish", 9),
            bg=GREEN, fg=WHITE
        )
        self.status_lbl.pack(side="right", padx=(0, 4))

        # ── Subtítulo ──
        sub = tk.Frame(self, bg=DARK, pady=8)
        sub.pack(fill="x", padx=20)
        tk.Label(
            sub, text="Simulador de Armário Inteligente",
            font=("Mulish", 11), bg=DARK, fg=GREEN
        ).pack(anchor="w")
        tk.Label(
            sub, text="Simula eventos de abertura e fecho tal como o hardware real",
            font=("Mulish", 9), bg=DARK, fg="#aaaaaa"
        ).pack(anchor="w")

        # ── Card principal ──
        self.card = tk.Frame(self, bg=WHITE, padx=20, pady=16, relief="flat", bd=0)
        self.card.pack(fill="x", padx=20, pady=(0, 8))

        # Armário
        self._section(self.card, "🗄️  Armário")
        self.cabinet_var = tk.StringVar()
        self.cabinet_cb = ttk.Combobox(
            self.card, textvariable=self.cabinet_var, state="readonly",
            font=("Mulish", 10), width=44
        )
        self.cabinet_cb.pack(fill="x", pady=(4, 12))

        # Técnico
        self._section(self.card, "👤  Técnico (collaborator)")
        self.collaborator_var = tk.StringVar()
        self.collaborator_cb = ttk.Combobox(
            self.card, textvariable=self.collaborator_var, state="readonly",
            font=("Mulish", 10), width=44
        )
        self.collaborator_cb.pack(fill="x", pady=(4, 12))

        # Modo / tipo de evento
        self._section(self.card, "⚡  Tipo de Evento")
        self.mode_var = tk.StringVar(value="OPEN")
        mode_frame = tk.Frame(self.card, bg=WHITE)
        mode_frame.pack(fill="x", pady=(4, 8))

        for val, label, color in [
            ("OPEN",  "🔓  Abertura de armário  (open event)", GREEN),
            ("CLOSE", "🔒  Fecho de armário com checklist  (close event)", BLUE),
        ]:
            rb = tk.Radiobutton(
                mode_frame, text=label, variable=self.mode_var,
                value=val, font=("Mulish", 10), bg=WHITE,
                activebackground=WHITE, fg=color,
                selectcolor=WHITE, cursor="hand2",
                command=self._on_mode_change,
            )
            rb.pack(anchor="w", pady=2)

        # ── Secção de ferramentas (visível apenas no modo CLOSE) ──
        self.tools_outer = tk.Frame(self.card, bg=WHITE)
        self.tools_outer.pack(fill="x", pady=(4, 0))

        self._section(self.tools_outer, "🔧  Ferramentas — marcar as que estão presentes no armário")
        self.tools_scroll_frame = tk.Frame(self.tools_outer, bg=WHITE)
        self.tools_scroll_frame.pack(fill="x", pady=(4, 6))

        self._toggle_tools_section()  # oculta inicialmente (modo OPEN)

        # ── Botões ──
        btn_frame = tk.Frame(self, bg=DARK)
        btn_frame.pack(fill="x", padx=20, pady=6)

        tk.Button(
            btn_frame, text="  ↺  Recarregar dados da API",
            font=("Mulish", 9), bg="#2a3a1a", fg="#aaaaaa",
            relief="flat", cursor="hand2", padx=10, pady=6,
            command=self._load_data_from_api
        ).pack(side="left")

        tk.Button(
            btn_frame, text="  ✈  Enviar Evento",
            font=("Mulish", 11, "bold"), bg=GREEN, fg=WHITE,
            relief="flat", cursor="hand2", padx=18, pady=8,
            activebackground=GREEN_DARK, activeforeground=WHITE,
            command=self._send_event
        ).pack(side="right")

        # ── Log ──
        log_header = tk.Frame(self, bg=DARK)
        log_header.pack(fill="x", padx=20, pady=(10, 4))
        tk.Label(
            log_header, text="📋  Log de eventos enviados",
            font=("Mulish", 9, "bold"), bg=DARK, fg="#aaaaaa"
        ).pack(side="left")
        tk.Button(
            log_header, text="limpar", font=("Mulish", 8),
            bg=DARK, fg="#555555", relief="flat", cursor="hand2",
            command=self._clear_log
        ).pack(side="right")

        log_frame = tk.Frame(self, bg="#0d1a05")
        log_frame.pack(fill="both", expand=True, padx=20, pady=(0, 16))

        self.log_text = tk.Text(
            log_frame, font=("Courier", 9), bg="#0d1a05", fg="#88cc44",
            relief="flat", state="disabled", wrap="word",
            padx=8, pady=6, cursor="arrow"
        )
        scrollbar = tk.Scrollbar(log_frame, command=self.log_text.yview,
                                  bg="#0d1a05", troughcolor="#0d1a05")
        self.log_text.configure(yscrollcommand=scrollbar.set)
        scrollbar.pack(side="right", fill="y")
        self.log_text.pack(fill="both", expand=True)

        self._log("Sistema iniciado. A verificar ligação à API...", color="grey")

        # Estilo combobox
        style = ttk.Style()
        style.theme_use("clam")
        style.configure("TCombobox", fieldbackground=GREY, background=GREY,
                         font=("Mulish", 10))

    def _section(self, parent, text):
        tk.Label(
            parent, text=text,
            font=("Mulish", 9, "bold"), bg=WHITE, fg="#555555"
        ).pack(anchor="w")

    def _on_mode_change(self):
        self._toggle_tools_section()

    def _toggle_tools_section(self):
        if self.mode_var.get() == "CLOSE":
            self.tools_outer.pack(fill="x", pady=(4, 0))
        else:
            self.tools_outer.pack_forget()

    # ─── LOG ─────────────────────────────────────────────────────────────────

    def _log(self, msg, color="green"):
        timestamp = datetime.now().strftime("%H:%M:%S")
        line = f"[{timestamp}]  {msg}\n"
        color_map = {
            "green":  "#88cc44",
            "red":    "#ff5555",
            "orange": "#F97316",
            "grey":   "#666666",
            "blue":   "#55aaff",
        }
        fg = color_map.get(color, "#88cc44")
        self.log_text.configure(state="normal")
        self.log_text.insert("end", line)
        idx_end  = self.log_text.index("end-1c")
        line_num = int(idx_end.split(".")[0])
        self.log_text.tag_add(f"c{line_num}", f"{line_num - 1}.0", f"{line_num}.0")
        self.log_text.tag_configure(f"c{line_num}", foreground=fg)
        self.log_text.configure(state="disabled")
        self.log_text.see("end")

    def _clear_log(self):
        self.log_text.configure(state="normal")
        self.log_text.delete("1.0", "end")
        self.log_text.configure(state="disabled")

    # ─── API — CARREGAR DADOS ────────────────────────────────────────────────

    def _load_data_from_api(self):
        self._log("A carregar dados da API...", color="grey")
        threading.Thread(target=self._fetch_data, daemon=True).start()

    def _fetch_data(self):
        """
        Carrega colaboradores, ferramentas e armários do backend.
        Campos esperados (JSON do Spring Boot):
          Collaborator: { id, firstName, lastName, role, suspended }
          Tool:         { id, description, currentStatus, lastUpdated }
          Cabinet:      { id, location, macAddress, capacity, networkStatus }
        """
        all_ok = True

        # Colaboradores  →  GET /collaborators
        try:
            r = requests.get(API_COLLABORATORS, timeout=3)
            r.raise_for_status()
            self.collaborators = r.json()
            self._log(f"✓  {len(self.collaborators)} colaboradores carregados  (/collaborators)", color="green")
        except Exception as e:
            self._log(f"⚠  /collaborators indisponível — usando dados mock  ({e})", color="orange")
            self.collaborators = MOCK_COLLABORATORS
            all_ok = False

        # Ferramentas  →  GET /tools
        try:
            r = requests.get(API_TOOLS, timeout=3)
            r.raise_for_status()
            self.tools = r.json()
            self._log(f"✓  {len(self.tools)} ferramentas carregadas  (/tools)", color="green")
        except Exception as e:
            self._log(f"⚠  /tools indisponível — usando dados mock  ({e})", color="orange")
            self.tools = MOCK_TOOLS
            all_ok = False

        # Armários  →  GET /cabinets
        try:
            r = requests.get(API_CABINETS, timeout=3)
            r.raise_for_status()
            self.cabinets = r.json()
            self._log(f"✓  {len(self.cabinets)} armários carregados  (/cabinets)", color="green")
        except Exception as e:
            self._log(f"⚠  /cabinets indisponível — usando dados mock  ({e})", color="orange")
            self.cabinets = MOCK_CABINETS
            all_ok = False

        self.after(0, self._refresh_combos)
        self.after(0, lambda: self._set_status(all_ok))

    def _set_status(self, online: bool):
        if online:
            self.status_dot.configure(fg=GREEN_LIGHT)
            self.status_lbl.configure(text="API online")
        else:
            self.status_dot.configure(fg=ORANGE)
            self.status_lbl.configure(text="modo mock")

    def _refresh_combos(self):
        # Armários
        cabinet_options = [
            f"{c['id']}  —  {c.get('location', '?')}  [{c.get('networkStatus', '?')}]"
            for c in self.cabinets
        ]
        self.cabinet_cb["values"] = cabinet_options
        if cabinet_options:
            self.cabinet_cb.current(0)

        # Colaboradores
        collab_options = [
            f"{c['id']}  —  {c.get('firstName', '')} {c.get('lastName', '')}  ({c.get('role', '?')})"
            for c in self.collaborators
        ]
        self.collaborator_cb["values"] = collab_options
        if collab_options:
            self.collaborator_cb.current(0)

        # Checkboxes de ferramentas (para modo CLOSE)
        self._rebuild_tool_checkboxes()

    def _rebuild_tool_checkboxes(self):
        """Reconstrói os checkboxes de ferramentas no painel de fecho."""
        for widget in self.tools_scroll_frame.winfo_children():
            widget.destroy()
        self._tool_check_vars.clear()

        for tool in self.tools:
            tid    = tool["id"]
            status = tool.get("currentStatus", "?")
            # Por omissão, marca como presente se está IN_CABINET
            default_present = (status == "IN_CABINET")
            var = tk.BooleanVar(value=default_present)
            self._tool_check_vars[tid] = var

            row = tk.Frame(self.tools_scroll_frame, bg=WHITE)
            row.pack(fill="x", pady=1)

            cb = tk.Checkbutton(
                row, variable=var, bg=WHITE, activebackground=WHITE,
                cursor="hand2", relief="flat"
            )
            cb.pack(side="left")

            status_color = {
                "IN_CABINET": "#3a8a0e",
                "IN_USE":     "#c85a00",
                "MISSING":    "#b81b1b",
            }.get(status, "#888")

            tk.Label(
                row,
                text=f"{tool.get('description', tid)}",
                font=("Mulish", 9, "bold"), bg=WHITE, fg="#1a1a1a"
            ).pack(side="left")

            tk.Label(
                row,
                text=f"  [{status}]  id:{tid}",
                font=("Mulish", 8), bg=WHITE, fg=status_color
            ).pack(side="left")

    # ─── ENVIAR EVENTO ───────────────────────────────────────────────────────

    def _send_event(self):
        # Validações
        if not self.cabinet_var.get():
            messagebox.showwarning("Campo em falta", "Seleciona um armário.")
            return
        if not self.collaborator_var.get():
            messagebox.showwarning("Campo em falta", "Seleciona um técnico.")
            return

        # Extrair IDs (formato "ID  —  ...")
        cabinet_id      = self.cabinet_var.get().split("—")[0].strip()
        collaborator_id = self.collaborator_var.get().split("—")[0].strip()
        mode            = self.mode_var.get()

        if mode == "OPEN":
            self._send_open_event(cabinet_id, collaborator_id)
        else:
            self._send_close_event(cabinet_id, collaborator_id)

    # ── Evento de abertura ──────────────────────────────────────────────────

    def _send_open_event(self, cabinet_id: str, collaborator_id: str):
        """
        POST /cabinets/{id}/events/open
        Body: { "collaboratorId": "..." }
        """
        url     = f"{API_CABINETS}/{cabinet_id}/events/open"
        payload = {"collaboratorId": collaborator_id}

        self._log(f"→  POST {url}", color="blue")
        self._log(f"   {json.dumps(payload, ensure_ascii=False)}", color="grey")

        threading.Thread(
            target=self._do_post, args=(url, payload), daemon=True
        ).start()

    # ── Evento de fecho ─────────────────────────────────────────────────────

    def _send_close_event(self, cabinet_id: str, collaborator_id: str):
        """
        POST /cabinets/{id}/events/close
        Body: {
          "collaboratorId": "...",
          "tools": [
            { "toolId": "TOOL-001", "present": true },
            { "toolId": "TOOL-003", "present": false },
            ...
          ]
        }
        A checkbox marcada = ferramenta presente no armário (não foi levada).
        A checkbox desmarcada = ferramenta ausente (foi levantada).
        """
        if not self._tool_check_vars:
            messagebox.showwarning(
                "Sem ferramentas",
                "Não há ferramentas carregadas para incluir no fecho."
            )
            return

        tools_list = [
            {"toolId": tid, "present": var.get()}
            for tid, var in self._tool_check_vars.items()
        ]

        url = f"{API_CABINETS}/{cabinet_id}/events/close"
        payload = {
            "collaboratorId": collaborator_id,
            "tools": tools_list,
        }

        self._log(f"→  POST {url}", color="blue")
        self._log(f"   collaboratorId: {collaborator_id}", color="grey")
        for t in tools_list:
            mark = "✓ presente" if t["present"] else "✗ ausente "
            self._log(f"   {mark}  {t['toolId']}", color="grey")

        threading.Thread(
            target=self._do_post, args=(url, payload), daemon=True
        ).start()

    # ── POST genérico ────────────────────────────────────────────────────────

    def _do_post(self, url: str, payload: dict):
        try:
            r = requests.post(
                url,
                json=payload,
                timeout=5,
                headers={"Content-Type": "application/json"},
            )
            if r.status_code in (200, 201):
                self.after(0, lambda: self._log(
                    f"✓  Sucesso  (HTTP {r.status_code}): {r.text[:120]}", color="green"
                ))
            else:
                self.after(0, lambda: self._log(
                    f"✗  Erro HTTP {r.status_code}: {r.text[:180]}", color="red"
                ))
        except requests.exceptions.ConnectionError:
            self.after(0, lambda: self._log(
                "✗  Sem ligação ao servidor. Confirma que o Spring Boot está a correr na porta 8080.",
                color="red"
            ))
        except Exception as e:
            self.after(0, lambda: self._log(f"✗  Erro inesperado: {e}", color="red"))

# ─── ENTRY POINT ─────────────────────────────────────────────────────────────

if __name__ == "__main__":
    app = CabinetSimulator()
    app.mainloop()