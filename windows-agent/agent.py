import os, time, socket, hashlib, platform, subprocess
from pathlib import Path
import psutil, requests

API = os.getenv("SPYX_API_URL", "http://127.0.0.1:8000").rstrip("/")
TOKEN = os.getenv("SPYX_API_TOKEN", "")
DEVICE = os.getenv("SPYX_DEVICE_NAME", socket.gethostname())
INTERVAL = int(os.getenv("SPYX_INTERVAL", "30"))
WATCH = [Path(p.strip()) for p in os.getenv("SPYX_WATCH_PATHS", "").split(";") if p.strip()]
BASELINE = {}

def send(kind, severity, message, details=None):
    if not TOKEN:
        print("Set SPYX_API_TOKEN before running.")
        raise SystemExit(2)
    payload = {"device": DEVICE, "platform": "windows", "event_type": kind,
               "severity": severity, "message": message, "details": details or {}}
    try:
        r = requests.post(API + "/api/events", json=payload,
                          headers={"Authorization": f"Bearer {TOKEN}"}, timeout=8)
        r.raise_for_status()
    except requests.RequestException as e:
        print("API error:", e)

def file_hash(path):
    h = hashlib.sha256()
    try:
        with path.open("rb") as f:
            for chunk in iter(lambda: f.read(65536), b""): h.update(chunk)
        return h.hexdigest()
    except (OSError, PermissionError):
        return None

def startup_entries():
    if platform.system() != "Windows": return []
    try:
        import winreg
        out = []
        for hive, keyname in [(winreg.HKEY_CURRENT_USER, r"Software\Microsoft\Windows\CurrentVersion\Run"),
                              (winreg.HKEY_LOCAL_MACHINE, r"Software\Microsoft\Windows\CurrentVersion\Run")]:
            try:
                with winreg.OpenKey(hive, keyname) as key:
                    i = 0
                    while True:
                        try:
                            name, value, _ = winreg.EnumValue(key, i); out.append({"name": name, "command": str(value)[:300]}); i += 1
                        except OSError: break
            except OSError: pass
        return out
    except Exception: return []

def scan():
    send("device_heartbeat", "info", "Windows endpoint is online",
         {"os": platform.platform(), "hostname": DEVICE, "python": platform.python_version()})
    procs = []
    for p in psutil.process_iter(["pid", "name", "username"]):
        try: procs.append(p.info)
        except (psutil.NoSuchProcess, psutil.AccessDenied): pass
    send("process_inventory", "info", f"Observed {len(procs)} accessible processes",
         {"processes": procs[:120]})
    conns = []
    for c in psutil.net_connections(kind="inet"):
        if c.status == psutil.CONN_ESTABLISHED:
            conns.append({"local": str(c.laddr), "remote": str(c.raddr), "pid": c.pid})
    send("network_inventory", "info", f"Observed {len(conns)} established connections",
         {"connections": conns[:100]})
    entries = startup_entries()
    send("startup_inventory", "info", f"Observed {len(entries)} startup entries", {"entries": entries[:100]})
    for folder in WATCH:
        if not folder.exists(): continue
        for path in folder.rglob("*"):
            if not path.is_file(): continue
            digest = file_hash(path)
            if digest is None: continue
            key = str(path)
            if key in BASELINE and BASELINE[key] != digest:
                send("file_integrity_change", "medium", "A watched file changed",
                     {"path": key, "previous_sha256": BASELINE[key], "current_sha256": digest})
            BASELINE[key] = digest

if __name__ == "__main__":
    print("SPY-X Windows agent started. Ctrl+C to stop.")
    while True:
        scan()
        time.sleep(max(15, INTERVAL))
