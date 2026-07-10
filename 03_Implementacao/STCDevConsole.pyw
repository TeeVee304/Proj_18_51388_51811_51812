import tkinter as tk
from tkinter import scrolledtext, messagebox
import subprocess
import threading
import socket
import shutil
import webbrowser
import platform
import os
import sys
from pathlib import Path

IS_WIN = platform.system() == "Windows"
BASE = Path(__file__).parent.resolve()

_mvnw = BASE / "app" / "BACKEND" / "toolmanager" / ("mvnw.cmd" if IS_WIN else "mvnw")
MVN = [str(_mvnw)] if _mvnw.exists() else (["mvn.cmd"] if IS_WIN else ["mvn"])
NPM = ["npm.cmd"] if IS_WIN else ["npm"]
PY = [sys.executable]

GATE_CACHE_LOCAL = BASE / "app" / "SIMULATOR" / "GATE" / "gate_cache.json"
ICON_PATH = BASE / "app" / "FRONTEND" / "client" / "public" / "stc-sm-logo.png"

SERVICES = {
    "backend": {
        "label_key": "svc_backend",
        "cmd": MVN + ["spring-boot:run"],
        "cwd": BASE / "app" / "BACKEND" / "toolmanager",
        "env": {},
        "url": None,
        "restartable": True,
        "port": 8080,
    },
    "frontend": {
        "label_key": "svc_frontend",
        "cmd": NPM + ["run", "dev"],
        "cwd": BASE / "app" / "FRONTEND" / "client",
        "env": {},
        "url": "http://localhost:5173",
        "port": 5173,
    },
    "cabinet": {
        "label_key": "svc_cabinet",
        "cmd": PY + ["cabinet.py"],
        "cwd": BASE / "app" / "SIMULATOR" / "CABINET",
        "env": {},
        "url": "http://localhost:5000",
        "deps": ["requests", "flask", "python-dotenv"],
        "clean_exits": [0, 1],
        "port": 5000,
    },
    "gate": {
        "label_key": "svc_gate",
        "cmd": PY + ["gate.py"],
        "cwd": BASE / "app" / "SIMULATOR" / "GATE",
        "env": {"CACHE_FILE_PATH": str(GATE_CACHE_LOCAL)},
        "url": "http://localhost:5001",
        "deps": ["flask", "python-dotenv", "requests"],
        "port": 5001,
    },
}


def free_port(port, log_fn=None, label="System"):
    killed = []
    try:
        if IS_WIN:
            out = subprocess.run(
                ["netstat", "-ano"],
                capture_output=True, text=True, creationflags=0x08000000,
            ).stdout
            pids = set()
            suffix = ":" + str(port)
            for line in out.splitlines():
                parts = line.split()
                if len(parts) >= 5 and parts[0].upper().startswith("TCP") \
                        and parts[3].upper() == "LISTENING" and parts[1].endswith(suffix):
                    pids.add(parts[4])
            for pid in pids:
                if pid and pid.isdigit() and int(pid) not in (0, os.getpid()):
                    subprocess.run(
                        ["taskkill", "/T", "/F", "/PID", pid],
                        capture_output=True, creationflags=0x08000000,
                    )
                    killed.append(pid)
        else:
            try:
                out = subprocess.run(
                    ["lsof", "-t", "-i", "tcp:" + str(port), "-sTCP:LISTEN"],
                    capture_output=True, text=True,
                ).stdout
                for pid in out.split():
                    if pid.isdigit() and int(pid) != os.getpid():
                        subprocess.run(["kill", "-9", pid], capture_output=True)
                        killed.append(pid)
            except FileNotFoundError:
                subprocess.run(["fuser", "-k", str(port) + "/tcp"], capture_output=True)
    except Exception as exc:
        if log_fn:
            log_fn(label, "Could not free port " + str(port) + ": " + str(exc) + "\n")
        return
    if log_fn and killed:
        log_fn(label, "Freed port " + str(port) + " (killed PID " + ", ".join(killed) + ")\n")

VITE_CACHE_PATHS = [
    BASE / "app" / "FRONTEND" / "client" / "node_modules" / ".vite",
    BASE / "app" / "FRONTEND" / "client" / "dist",
]
CABINET_QUEUE = BASE / "app" / "SIMULATOR" / "CABINET" / "local_queue.json"
SECURITY_KEYWORDS = ("hmac", "jwt", "token", "hash", "bcrypt", "secret", "auth", "cipher", "encrypt", "decrypt",
                     "signature")
ERROR_KEYWORDS = ("error", "erro", "exception", "failed", "failure", "fatal", "traceback",
                  "cannot", "can't", "refused", "denied", "crash")
WARNING_KEYWORDS = ("warning", "warn", "deprecated", "aviso")
IGNORE_PATTERNS = ("0 errors", "no errors", "error-free", "errorhandler", "0 vulnerabilities")

BG = "#1e1e1e"
BG2 = "#252526"
BG3 = "#2d2d2d"
FG = "#cccccc"
FG_DIM = "#555555"
GREEN = "#6dbb5a"
YELLOW = "#e5c07b"
RED = "#e06c75"

STRINGS = {
    "en": {
        "title": "STCSM - Developer Console",
        "lang_btn": "PT",
        "lang_busy_title": "Language",
        "lang_busy_msg": "Stop all services before changing language.",
        "sec_database": " Database ",
        "sec_services": " Services ",
        "sec_actions": " Actions ",
        "sec_console": " Console ",
        "svc_backend": "Backend",
        "svc_frontend": "Frontend",
        "svc_cabinet": "Cabinet Simulator",
        "svc_gate": "Gate Simulator",
        "start": "Start",
        "stop": "Stop",
        "restart": "Restart",
        "open": "Open",
        "clear": "Clear",
        "btn_start_stack": "Start All",
        "btn_stop_all": "Stop All",
        "btn_clean_vite": "Clean Vite Cache",
        "btn_clean_cabinet": "Clear Cabinet Queue",
        "btn_wipe_console": "Wipe Console",
        "btn_frontend": "Open Frontend",
        "btn_swagger": "Open Swagger",
        "db_label": "PostgreSQL",
        "db_reachable": "reachable",
        "db_unreachable": "unreachable",
        "db_checking": "checking…",
        "btn_db_check": "Check",
        "btn_db_start": "Start Service",
        "btn_pgadmin": "Open pgAdmin",
        "db_start_ok": "PostgreSQL service started.",
        "db_start_fail": "Could not start service — open pgAdmin manually.",
        "db_no_pgadmin": "pgAdmin not found in standard paths.",
        "status_off": "off",
        "status_starting": "starting…",
        "status_running": "running",
        "status_not_found": "not found",
        "status_error": "error",
        "stopping": "Stopping…",
        "cmd_not_found": "ERROR: command not found",
        "nothing_clean": "Nothing to clean.",
        "removed": "Removed",
        "failed": "Failed",
        "quit_title": "Quit",
        "quit_msg": "Services are still running. Stop them and quit?",
        "port_lbl": "Port",
    },
    "pt": {
        "title": "STCSM - Consola de Desenvolvimento",
        "lang_btn": "EN",
        "lang_busy_title": "Idioma",
        "lang_busy_msg": "Pare todos os serviços antes de mudar o idioma.",
        "sec_database": " Base de Dados ",
        "sec_services": " Serviços ",
        "sec_actions": " Ações ",
        "sec_console": " Consola ",
        "svc_backend": "Backend",
        "svc_frontend": "Frontend",
        "svc_cabinet": "Simulador Armário",
        "svc_gate": "Simulador Cancela",
        "start": "Iniciar",
        "stop": "Parar",
        "restart": "Reiniciar",
        "open": "Abrir",
        "clear": "Limpar",
        "btn_start_stack": "Start All",
        "btn_stop_all": "Parar Tudo",
        "btn_clean_vite": "Limpar Cache Vite",
        "btn_clean_cabinet": "Limpar Registo Cabinet",
        "btn_wipe_console": "Limpar Consola",
        "btn_frontend": "Abrir Frontend",
        "btn_swagger": "Abrir Swagger",
        "db_label": "PostgreSQL",
        "db_reachable": "acessível",
        "db_unreachable": "inacessível",
        "db_checking": "a verificar…",
        "btn_db_check": "Verificar",
        "btn_db_start": "Iniciar Serviço",
        "btn_pgadmin": "Abrir pgAdmin",
        "db_start_ok": "Serviço PostgreSQL iniciado.",
        "db_start_fail": "Não foi possível iniciar — abra o pgAdmin manualmente.",
        "db_no_pgadmin": "pgAdmin não encontrado nos caminhos padrão.",
        "status_off": "inativo",
        "status_starting": "a iniciar…",
        "status_running": "ativo",
        "status_not_found": "não encontrado",
        "status_error": "erro",
        "stopping": "A parar…",
        "cmd_not_found": "ERRO: comando não encontrado",
        "nothing_clean": "Nada a limpar.",
        "removed": "Removido",
        "failed": "Falhou",
        "quit_title": "Sair",
        "quit_msg": "Há serviços ativos. Parar tudo e sair?",
        "port_lbl": "Porta",
    },
}

_LANG = ["en"]


def t(key):
    return STRINGS[_LANG[0]].get(key, key)


class ServiceRow:
    def __init__(self, parent, key, cfg, log_fn):
        self.key = key
        self.cfg = cfg
        self.log = log_fn
        self.proc = None
        self._lock = threading.Lock()
        self._stopping = False

        self.frame = tk.Frame(parent, bg=BG)

        self.dot = tk.Label(self.frame, text="●", fg=FG_DIM, bg=BG,
                            font=("Consolas", 13))
        self.dot.pack(side="left", padx=(6, 4))

        tk.Label(self.frame, text=t(cfg["label_key"]), width=18, anchor="w",
                 bg=BG, fg=FG, font=("Segoe UI", 10)).pack(side="left")

        self.status_lbl = tk.Label(self.frame, text=t("status_off"), width=12,
                                   anchor="w", bg=BG, fg=FG_DIM,
                                   font=("Consolas", 9))
        self.status_lbl.pack(side="left", padx=4)

        b = dict(bg=BG3, fg=FG, activebackground="#3a3a3a", activeforeground="#fff",
                 relief="flat", font=("Segoe UI", 9), padx=10, pady=3,
                 cursor="hand2", bd=0)

        self.port_entry = None
        if cfg.get("port"):
            tk.Label(self.frame, text=t("port_lbl"), bg=BG, fg=FG_DIM,
                     font=("Segoe UI", 8)).pack(side="left", padx=(4, 2))
            self.port_entry = tk.Entry(self.frame, width=6, bg=BG3, fg=FG,
                                       insertbackground=FG, relief="flat",
                                       font=("Consolas", 9), justify="center")
            self.port_entry.insert(0, str(cfg["port"]))
            self.port_entry.pack(side="left", padx=(0, 6))

        self.btn_start = tk.Button(self.frame, text=t("start"), command=self.start, **b)
        self.btn_start.pack(side="left", padx=(0, 3))

        self.btn_stop = tk.Button(self.frame, text=t("stop"), state="disabled",
                                  command=self.stop, **b)
        self.btn_stop.pack(side="left", padx=(0, 3))

        if cfg.get("restartable"):
            self.btn_restart = tk.Button(self.frame, text=t("restart"),
                                         state="disabled", command=self.restart, **b)
            self.btn_restart.pack(side="left", padx=(0, 3))
        else:
            self.btn_restart = None

        if cfg.get("url"):
            tk.Button(self.frame, text=t("open"),
                      command=lambda: webbrowser.open(cfg["url"]),
                      **b).pack(side="left")

    def _status(self, color, text):
        self.dot.config(fg=color)
        self.status_lbl.config(text=text, fg=color)

    def _get_port(self):
        if self.port_entry is not None:
            raw = self.port_entry.get().strip()
            if raw.isdigit():
                return int(raw)
            return None
        return self.cfg.get("port")

    def _stream(self, pipe):
        try:
            for raw in iter(pipe.readline, b""):
                line = raw.decode("utf-8", errors="replace").rstrip()
                if line:
                    self.log(t(self.cfg["label_key"]), line + "\n")
        except Exception:
            pass

    def start(self):
        with self._lock:
            if self.proc and self.proc.poll() is None:
                return
        self._status(YELLOW, t("status_starting"))
        self.btn_start.config(state="disabled")
        self.btn_stop.config(state="normal")
        if self.btn_restart:
            self.btn_restart.config(state="normal")
        threading.Thread(target=self._run, daemon=True).start()

    def _run(self):
        try:
            port = self._get_port()
            if port:
                free_port(port, self.log, t(self.cfg["label_key"]))
            for dep in self.cfg.get("deps", []):
                self.log(t(self.cfg["label_key"]), f"pip install {dep}\n")
                subprocess.run(
                    PY + ["-m", "pip", "install", dep, "--quiet"],
                    capture_output=True,
                )
            env = {**os.environ, **self.cfg["env"]}
            flags = (subprocess.CREATE_NEW_PROCESS_GROUP | 0x08000000) if IS_WIN else 0
            self.proc = subprocess.Popen(
                self.cfg["cmd"], cwd=self.cfg["cwd"], env=env,
                stdout=subprocess.PIPE, stderr=subprocess.STDOUT,
                bufsize=0, creationflags=flags,
            )
            self.frame.after(0, lambda: self._status(GREEN, t("status_running")))
            threading.Thread(target=self._stream, args=(self.proc.stdout,),
                             daemon=True).start()
            self.proc.wait()
            code = self.proc.returncode
            clean = [0, None, -15, -2] + self.cfg.get("clean_exits", [])
            if self._stopping or code in clean:
                self.frame.after(0, lambda: self._status(FG_DIM, t("status_off")))
            else:
                self.frame.after(0, lambda: self._status(RED, f"{t('status_error')} ({code})"))
        except FileNotFoundError:
            self.log(t(self.cfg["label_key"]),
                     f"{t('cmd_not_found')}: {self.cfg['cmd'][0]}\n")
            self.frame.after(0, lambda: self._status(RED, t("status_not_found")))
        except Exception as exc:
            self.log(t(self.cfg["label_key"]), f"{t('status_error')}: {exc}\n")
            self.frame.after(0, lambda: self._status(RED, t("status_error")))
        finally:
            self.frame.after(0, self._reset_btns)

    def _reset_btns(self):
        self.btn_start.config(state="normal")
        self.btn_stop.config(state="disabled")
        if self.btn_restart:
            self.btn_restart.config(state="disabled")

    def restart(self):
        def _do():
            self.stop()
            import time
            time.sleep(1)
            self.start()

        threading.Thread(target=_do, daemon=True).start()

    def stop(self):
        with self._lock:
            if self.proc and self.proc.poll() is None:
                self._stopping = True
                self.log(t(self.cfg["label_key"]), t("stopping") + "\n")
                try:
                    if IS_WIN:
                        subprocess.run(
                            ["taskkill", "/T", "/F", "/PID", str(self.proc.pid)],
                            capture_output=True, creationflags=0x08000000,
                        )
                    else:
                        import os as _os, signal as _s
                        _os.killpg(_os.getpgid(self.proc.pid), _s.SIGTERM)
                    try:
                        self.proc.wait(timeout=6)
                    except subprocess.TimeoutExpired:
                        self.proc.kill()
                except Exception:
                    pass
                finally:
                    self._stopping = False
        self._status(FG_DIM, t("status_off"))
        self._reset_btns()


class DevConsole(tk.Tk):
    def __init__(self):
        super().__init__()
        self.title(t("title"))
        self.configure(bg=BG)
        self.minsize(740, 560)
        if ICON_PATH.exists():
            self._icon = tk.PhotoImage(file=str(ICON_PATH))
            self.iconphoto(True, self._icon)
        self._build()
        self._autoscroll = True
        self.protocol("WM_DELETE_WINDOW", self._on_close)

    def _build(self):

        hdr = tk.Frame(self, bg=BG2, pady=9)
        hdr.pack(fill="x")
        tk.Label(hdr, text=t("title"), bg=BG2, fg="#ffffff",
                 font=("Segoe UI", 12, "bold"), padx=14).pack(side="left")
        tk.Button(hdr, text=t("lang_btn"), command=self._toggle_lang,
                  bg=BG2, fg=FG_DIM, activebackground=BG3, activeforeground=FG,
                  relief="flat", font=("Segoe UI", 9), padx=8, pady=2,
                  cursor="hand2", bd=0).pack(side="right", padx=10)
        tk.Frame(self, bg="#333333", height=1).pack(fill="x")

        b = dict(bg=BG3, fg=FG, activebackground="#3a3a3a", activeforeground="#fff",
                 relief="flat", font=("Segoe UI", 9), padx=12, pady=4,
                 cursor="hand2", bd=0)

        svc_frame = tk.LabelFrame(self, text=t("sec_services"), bg=BG, fg=FG_DIM,
                                  font=("Segoe UI", 8), bd=1, relief="groove",
                                  padx=6, pady=6)
        svc_frame.pack(fill="x", padx=14, pady=(12, 4))
        self.rows = {}
        for key, cfg in SERVICES.items():
            row = ServiceRow(svc_frame, key, cfg, self._log)
            row.frame.pack(fill="x", pady=2)
            self.rows[key] = row

        act_frame = tk.LabelFrame(self, text=t("sec_actions"), bg=BG, fg=FG_DIM,
                                  font=("Segoe UI", 8), bd=1, relief="groove",
                                  padx=8, pady=6)
        act_frame.pack(fill="x", padx=14, pady=4)

        r1 = tk.Frame(act_frame, bg=BG)
        r1.pack(fill="x")
        tk.Button(r1, text=t("btn_start_stack"), command=self._start_stack, **b).pack(side="left", padx=(0, 4))
        tk.Button(r1, text=t("btn_stop_all"), command=self._stop_all, **b).pack(side="left", padx=(0, 12))
        tk.Button(r1, text=t("btn_clean_vite"), command=self._clean_vite, **b).pack(side="left", padx=(0, 4))
        tk.Button(r1, text=t("btn_clean_cabinet"), command=self._clean_cabinet, **b).pack(side="left", padx=(0, 12))
        tk.Button(r1, text=t("btn_wipe_console"), command=self._clear, **b).pack(side="left")

        log_frame = tk.LabelFrame(self, text=t("sec_console"), bg=BG, fg=FG_DIM,
                                  font=("Segoe UI", 8), bd=1, relief="groove",
                                  padx=6, pady=4)
        log_frame.pack(fill="both", expand=True, padx=14, pady=(4, 12))

        self.log_box = scrolledtext.ScrolledText(
            log_frame, bg="#0d0d0d", fg="#abb2bf", insertbackground="#fff",
            font=("Consolas", 9), state="disabled", relief="flat", bd=0)
        self.log_box.pack(fill="both", expand=True)

        for label, color in (
                ("Backend", "#61afef"),
                ("Frontend", "#98c379"),
                ("Cabinet Simulator", "#e5c07b"),
                ("Simulador Armário", "#e5c07b"),
                ("Gate Simulator", "#c678dd"),
                ("Simulador Cancela", "#c678dd"),
                ("DB", "#56b6c2"),
                ("SECURITY", "#c678dd"),
        ):
            self.log_box.tag_config(label, foreground=color)
        self.log_box.tag_config("ERROR", foreground=RED)
        self.log_box.tag_config("WARNING", foreground=YELLOW)

        btn_bar = tk.Frame(log_frame, bg=BG)
        btn_bar.pack(anchor="e", pady=(3, 0))

        self.btn_scroll = tk.Button(btn_bar, text="Auto-scroll ON",
                                    command=self._toggle_scroll,
                                    bg=BG, fg=GREEN, relief="flat", font=("Segoe UI", 8),
                                    cursor="hand2", bd=0)
        self.btn_scroll.pack(side="left", padx=(0, 8))

        tk.Button(btn_bar, text=t("clear"), command=self._clear,
                  bg=BG, fg=FG_DIM, relief="flat", font=("Segoe UI", 8),
                  cursor="hand2", bd=0).pack(side="left")

    def _log(self, label, text):
        def _append():
            self.log_box.config(state="normal")
            self.log_box.insert("end", f"[{label}] ", label)
            low = text.lower()
            if any(p in low for p in IGNORE_PATTERNS):
                self.log_box.insert("end", text)
            elif any(kw in low for kw in ERROR_KEYWORDS):
                self.log_box.insert("end", text, "ERROR")
            elif any(kw in low for kw in WARNING_KEYWORDS):
                self.log_box.insert("end", text, "WARNING")
            elif any(kw in low for kw in SECURITY_KEYWORDS):
                self.log_box.insert("end", text, "SECURITY")
            else:
                self.log_box.insert("end", text)
            if self._autoscroll:
                self.log_box.see("end")
            self.log_box.config(state="disabled")

        self.after(0, _append)

    def _toggle_scroll(self):
        self._autoscroll = not self._autoscroll
        if self._autoscroll:
            self.btn_scroll.config(text="Auto-scroll: ON", fg=GREEN)
        else:
            self.btn_scroll.config(text="Auto-scroll: OFF", fg=RED)

    def _clear(self):
        self.log_box.config(state="normal")
        self.log_box.delete("1.0", "end")
        self.log_box.config(state="disabled")

    def _start_stack(self):
        for key in ("backend", "frontend", "cabinet", "gate"):
            self.rows[key].start()

    def _stop_all(self):
        for row in self.rows.values():
            row.stop()

    def _clean(self, paths, title):
        removed, failed = [], []
        for path in paths:
            if path.exists():
                try:
                    shutil.rmtree(path) if path.is_dir() else path.unlink()
                    removed.append(path.name)
                except Exception as exc:
                    failed.append(f"{path.name}: {exc}")
        parts = []
        if removed:
            parts.append(f"{t('removed')}:\n  " + "\n  ".join(removed))
        if failed:
            parts.append(f"{t('failed')}:\n  " + "\n  ".join(failed))
        result = "\n\n".join(parts) if parts else t("nothing_clean")
        self._log("System", result.replace("\n", " | ") + "\n")
        messagebox.showinfo(title, result, parent=self)

    def _clean_vite(self):
        self._clean(VITE_CACHE_PATHS, t("btn_clean_vite"))

    def _clean_cabinet(self):
        self._clean([CABINET_QUEUE], t("btn_clean_cabinet"))

    def _toggle_lang(self):
        if any(r.proc and r.proc.poll() is None for r in self.rows.values()):
            messagebox.showinfo(t("lang_busy_title"), t("lang_busy_msg"), parent=self)
            return
        _LANG[0] = "pt" if _LANG[0] == "en" else "en"
        self.title(t("title"))
        for w in self.winfo_children():
            w.destroy()
        self._build()

    def _on_close(self):
        if any(r.proc and r.proc.poll() is None for r in self.rows.values()):
            if not messagebox.askyesno(t("quit_title"), t("quit_msg"), parent=self):
                return
            self._stop_all()
        self.destroy()


if __name__ == "__main__":
    DevConsole().mainloop()
