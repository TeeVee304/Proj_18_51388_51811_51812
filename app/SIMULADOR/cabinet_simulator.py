"""
TAP Maintenance — Simulador de Armário Inteligente
Componente 4 — LEIM-STC-SM-Projeto-18

Simula o hardware do armário: envia POST /api/events ao Spring Boot
tal como o Raspberry Pi faria na instalação real.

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

API_BASE = "http://localhost:8080"
API_EVENT = f"{API_BASE}/api/events"
API_USERS = f"{API_BASE}/api/users"
API_TOOLS = f"{API_BASE}/api/tools"

# Cor TAP verde
GREEN       = "#6DC02E"
GREEN_DARK  = "#4a8a1e"
GREEN_LIGHT = "#e8f5d9"
DARK        = "#1a2e0a"
GREY        = "#f4f4f4"
WHITE       = "#ffffff"
RED         = "#e53935"
ORANGE      = "#F97316"

# ─── JANELA PRINCIPAL ─────────────────────────────────────────────────────────

class CabinetSimulator(tk.Tk):
    def __init__(self):
        super().__init__()

        self.title("TAP — Simulador de Armário")
        self.geometry("520x700")
        self.resizable(False, False)
        self.configure(bg=DARK)

        # Ícone (usa o mesmo tap-icon.png se estiver disponível)
        try:
            self.iconphoto(True, tk.PhotoImage(file="tap-icon.png"))
        except Exception:
            pass

        # Estado
        self.users = []   # lista de dicts {cartao, nome, tipo}
        self.tools = []   # lista de dicts {id, tipo, estado_atual, armario_id}
        self.log_lines = []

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
            header, text="API desconhecida", font=("Mulish", 9),
            bg=GREEN, fg=WHITE
        )
        self.status_lbl.pack(side="right", padx=(0, 4))

        # ── Subtítulo ──
        sub = tk.Frame(self, bg=DARK, pady=10)
        sub.pack(fill="x", padx=20)
        tk.Label(
            sub, text="Simulador de Armário Inteligente",
            font=("Mulish", 11), bg=DARK, fg=GREEN
        ).pack(anchor="w")
        tk.Label(
            sub, text="Simula o envio de eventos tal como o hardware real",
            font=("Mulish", 9), bg=DARK, fg="#aaaaaa"
        ).pack(anchor="w")

        # ── Card principal ──
        card = tk.Frame(self, bg=WHITE, padx=20, pady=18,
                        relief="flat", bd=0)
        card.pack(fill="x", padx=20, pady=(0, 10))

        # Técnico
        self._section(card, "👤  Técnico (cartão)")
        self.user_var = tk.StringVar()
        self.user_cb = ttk.Combobox(
            card, textvariable=self.user_var, state="readonly",
            font=("Mulish", 10), width=40
        )
        self.user_cb.pack(fill="x", pady=(4, 12))

        # Ferramenta
        self._section(card, "🔧  Ferramenta")
        self.tool_var = tk.StringVar()
        self.tool_cb = ttk.Combobox(
            card, textvariable=self.tool_var, state="readonly",
            font=("Mulish", 10), width=40
        )
        self.tool_cb.pack(fill="x", pady=(4, 12))

        # Ação
        self._section(card, "⚡  Ação")
        self.action_var = tk.StringVar(value="CHECKOUT")
        action_frame = tk.Frame(card, bg=WHITE)
        action_frame.pack(fill="x", pady=(4, 12))

        for val, label, color in [
            ("CHECKOUT", "🔓  Levantar ferramenta", GREEN),
            ("CHECKIN",  "🔒  Devolver ferramenta", "#1565C0"),
        ]:
            rb = tk.Radiobutton(
                action_frame, text=label, variable=self.action_var,
                value=val, font=("Mulish", 10), bg=WHITE,
                activebackground=WHITE, fg=color,
                selectcolor=WHITE, cursor="hand2"
            )
            rb.pack(anchor="w", pady=2)

        # Armário ID (opcional override)
        self._section(card, "🗄️  Armário ID  (opcional — deixar vazio = automático)")
        self.cabinet_var = tk.StringVar()
        tk.Entry(
            card, textvariable=self.cabinet_var,
            font=("Mulish", 10), width=20, relief="solid", bd=1
        ).pack(anchor="w", pady=(4, 6))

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
        style.configure("TCombobox",
                         fieldbackground=GREY,
                         background=GREY,
                         font=("Mulish", 10))

    def _section(self, parent, text):
        tk.Label(
            parent, text=text,
            font=("Mulish", 9, "bold"), bg=WHITE, fg="#555555"
        ).pack(anchor="w")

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
        # Colorir última linha inserida
        idx_end = self.log_text.index("end-1c")
        line_num = int(idx_end.split(".")[0])
        self.log_text.tag_add(f"c{line_num}", f"{line_num - 1}.0", f"{line_num}.0")
        self.log_text.tag_configure(f"c{line_num}", foreground=fg)
        self.log_text.configure(state="disabled")
        self.log_text.see("end")

    def _clear_log(self):
        self.log_text.configure(state="normal")
        self.log_text.delete("1.0", "end")
        self.log_text.configure(state="disabled")

    # ─── API ─────────────────────────────────────────────────────────────────

    def _load_data_from_api(self):
        """Tenta carregar users e tools da API. Se falhar, usa dados mock."""
        self._log("A carregar dados da API...", color="grey")
        threading.Thread(target=self._fetch_data, daemon=True).start()

    def _fetch_data(self):
        ok = True

        # Utilizadores
        try:
            r = requests.get(API_USERS, timeout=3)
            r.raise_for_status()
            self.users = r.json()
            self._log(f"✓  {len(self.users)} utilizadores carregados da API", color="green")
        except Exception as e:
            self._log(f"⚠  API /users indisponível — usando dados mock ({e})", color="orange")
            self.users = MOCK_USERS
            ok = False

        # Ferramentas
        try:
            r = requests.get(API_TOOLS, timeout=3)
            r.raise_for_status()
            self.tools = r.json()
            self._log(f"✓  {len(self.tools)} ferramentas carregadas da API", color="green")
        except Exception as e:
            self._log(f"⚠  API /tools indisponível — usando dados mock ({e})", color="orange")
            self.tools = MOCK_TOOLS
            ok = False

        # Atualiza UI na thread principal
        self.after(0, self._refresh_combos)
        self.after(0, lambda: self._set_status(ok))

    def _set_status(self, online: bool):
        if online:
            self.status_dot.configure(fg=GREEN_LIGHT)
            self.status_lbl.configure(text="API online")
        else:
            self.status_dot.configure(fg=ORANGE)
            self.status_lbl.configure(text="modo mock")

    def _refresh_combos(self):
        user_options = [
            f"{u['cartao']}  —  {u['nome']}  ({u['tipo']})"
            for u in self.users
        ]
        self.user_cb["values"] = user_options
        if user_options:
            self.user_cb.current(0)

        tool_options = [
            f"{t['id']}  —  {t['tipo']}  [{t.get('estado_atual', '?')}]"
            for t in self.tools
        ]
        self.tool_cb["values"] = tool_options
        if tool_options:
            self.tool_cb.current(0)

    # ─── ENVIAR EVENTO ───────────────────────────────────────────────────────

    def _send_event(self):
        # Validação
        if not self.user_var.get():
            messagebox.showwarning("Campo em falta", "Seleciona um técnico.")
            return
        if not self.tool_var.get():
            messagebox.showwarning("Campo em falta", "Seleciona uma ferramenta.")
            return

        # Extrair IDs dos combobox (formato "ID  —  ...")
        user_id  = self.user_var.get().split("—")[0].strip()
        tool_id  = self.tool_var.get().split("—")[0].strip()
        action   = self.action_var.get()
        cabinet_id = self.cabinet_var.get().strip() or None

        # Inferir armário da ferramenta se não especificado
        if cabinet_id is None:
            matched = next((t for t in self.tools if str(t["id"]) == str(tool_id)), None)
            if matched:
                cabinet_id = matched.get("armario_id", 1)
            else:
                cabinet_id = 1

        payload = {
            "tool_id":    tool_id,
            "user_id":    user_id,
            "cabinet_id": cabinet_id,
            "acao":       action,
            "timestamp":  datetime.now().isoformat()
        }

        self._log(f"→  POST {API_EVENT}", color="blue")
        self._log(f"   {json.dumps(payload, ensure_ascii=False)}", color="grey")

        threading.Thread(
            target=self._do_post, args=(payload,), daemon=True
        ).start()

    def _do_post(self, payload):
        try:
            r = requests.post(
                API_EVENT,
                json=payload,
                timeout=5,
                headers={"Content-Type": "application/json"}
            )
            if r.status_code in (200, 201):
                self.after(0, lambda: self._log(
                    f"✓  Evento registado com sucesso  (HTTP {r.status_code})", color="green"
                ))
            else:
                self.after(0, lambda: self._log(
                    f"✗  Erro HTTP {r.status_code}: {r.text[:120]}", color="red"
                ))
        except requests.exceptions.ConnectionError:
            self.after(0, lambda: self._log(
                "✗  Sem ligação ao servidor. Confirma que o Spring Boot está a correr.",
                color="red"
            ))
        except Exception as e:
            self.after(0, lambda: self._log(f"✗  Erro: {e}", color="red"))

# ─── DADOS MOCK (quando API está offline) ────────────────────────────────────

MOCK_USERS = [
    {"cartao": "T001", "nome": "Ana Silva",    "tipo": "Técnico"},
    {"cartao": "T002", "nome": "Bruno Costa",  "tipo": "Técnico"},
    {"cartao": "S001", "nome": "Carlos Melo",  "tipo": "Supervisor"},
]

MOCK_TOOLS = [
    {"id": 1, "tipo": "Chave de Roquete",  "estado_atual": "disponivel", "armario_id": 1},
    {"id": 2, "tipo": "Torquímetro",       "estado_atual": "disponivel", "armario_id": 1},
    {"id": 3, "tipo": "Multímetro",        "estado_atual": "em uso",     "armario_id": 2},
    {"id": 4, "tipo": "Berbequim",         "estado_atual": "disponivel", "armario_id": 2},
    {"id": 5, "tipo": "Alicate de Corte",  "estado_atual": "disponivel", "armario_id": 1},
]

# ─── ENTRY POINT ─────────────────────────────────────────────────────────────

if __name__ == "__main__":
    app = CabinetSimulator()
    app.mainloop()
