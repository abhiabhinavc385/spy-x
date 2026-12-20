import os, sqlite3, json, time
from pathlib import Path
from fastapi import FastAPI, Header, HTTPException
from fastapi.responses import HTMLResponse
from pydantic import BaseModel, Field

DB = Path(__file__).with_name("spyx.db")
TOKEN = os.getenv("SPYX_API_TOKEN", "CHANGE-ME")
app = FastAPI(title="SPY-X Security API", version="1.0")

def db():
    con = sqlite3.connect(DB)
    con.row_factory = sqlite3.Row
    return con

with db() as con:
    con.execute("""CREATE TABLE IF NOT EXISTS events (
        id INTEGER PRIMARY KEY AUTOINCREMENT,
        ts REAL NOT NULL, device TEXT NOT NULL, platform TEXT NOT NULL,
        event_type TEXT NOT NULL, severity TEXT NOT NULL, message TEXT NOT NULL,
        details TEXT NOT NULL)""")

class Event(BaseModel):
    device: str = Field(min_length=1, max_length=100)
    platform: str = Field(min_length=1, max_length=30)
    event_type: str = Field(min_length=1, max_length=80)
    severity: str = Field(default="info", pattern="^(info|low|medium|high|critical)$")
    message: str = Field(min_length=1, max_length=500)
    details: dict = Field(default_factory=dict)

def auth(authorization):
    if not authorization or authorization != f"Bearer {TOKEN}" or TOKEN == "CHANGE-ME":
        raise HTTPException(401, "Invalid API token. Configure SPYX_API_TOKEN.")

@app.post("/api/events")
def ingest(event: Event, authorization: str | None = Header(default=None)):
    auth(authorization)
    with db() as con:
        con.execute("INSERT INTO events(ts,device,platform,event_type,severity,message,details) VALUES(?,?,?,?,?,?,?)",
                    (time.time(), event.device, event.platform, event.event_type,
                     event.severity, event.message, json.dumps(event.details)[:12000]))
    return {"ok": True}

@app.get("/api/events")
def events(limit: int = 100, authorization: str | None = Header(default=None)):
    auth(authorization)
    limit = max(1, min(limit, 500))
    with db() as con:
        rows = con.execute("SELECT * FROM events ORDER BY id DESC LIMIT ?", (limit,)).fetchall()
    return [dict(r) | {"details": json.loads(r["details"])} for r in rows]

@app.get("/api/summary")
def summary(authorization: str | None = Header(default=None)):
    auth(authorization)
    with db() as con:
        total = con.execute("SELECT COUNT(*) n FROM events").fetchone()["n"]
        devices = con.execute("SELECT COUNT(DISTINCT device) n FROM events").fetchone()["n"]
        alerts = con.execute("SELECT COUNT(*) n FROM events WHERE severity IN ('medium','high','critical')").fetchone()["n"]
    return {"events": total, "devices": devices, "alerts": alerts}

@app.get("/", response_class=HTMLResponse)
def dashboard():
    return HTMLResponse(Path(__file__).resolve().parent.parent.joinpath("dashboard/index.html").read_text(encoding="utf-8"))
