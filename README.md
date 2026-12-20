# SPY-X — Defensive Cybersecurity Monitor

SPY-X is a consent-based security demonstration for Windows and Android.

## Architecture
- `server/`: FastAPI + SQLite event receiver and dashboard API.
- `windows-agent/`: Python endpoint monitor (process inventory, established network connections, startup entries, optional file-integrity checks).
- `dashboard/`: Browser dashboard polling the API.
- `android/`: Native Kotlin starter app. It reports its own device/app security posture and connectivity; Android sandbox restrictions prevent unrestricted inspection of other apps.

## Quick start (Windows server)
1. Install Python 3.10+.
2. `cd server`
3. `python -m venv .venv`
4. Activate it, then `pip install -r requirements.txt`
5. Set an API token:
   - PowerShell: `$env:SPYX_API_TOKEN="replace-with-a-long-random-token"`
6. Run: `uvicorn app:app --host 0.0.0.0 --port 8000`
7. Open `http://127.0.0.1:8000/`

For a LAN demo, use the host PC's private IP and a trusted Wi-Fi network. For deployment beyond localhost, put the API behind HTTPS and use a strong unique token per installation. Do not expose port 8000 directly to the public internet.

## Windows agent
1. `cd windows-agent`
2. `pip install -r requirements.txt`
3. Set `$env:SPYX_API_URL="http://127.0.0.1:8000"` and `$env:SPYX_API_TOKEN` to the same token.
4. Optional: set `$env:SPYX_DEVICE_NAME="Demo-Windows-PC"`.
5. Run `python agent.py`.

The agent sends a small inventory periodically. It does not capture keystrokes, screenshots, microphone/camera data, browser contents, passwords, or private files. File integrity checks only cover paths explicitly listed in `SPYX_WATCH_PATHS`.

## Android
### Build the APK with GitHub Actions (no Android Studio required)

1. Push this project to a GitHub repository on the `main` branch.
2. Open the repository's **Actions** tab and select **Build SPY-X Android APK**.
3. Click **Run workflow** (or push a change under `android/`).
4. When the workflow finishes successfully, open the run and download the `spy-x-debug-apk` artifact.
5. Extract the artifact ZIP to get `app-debug.apk`, then install it on a device you own or have permission to test.

The workflow uses Java 17, Android SDK platform 35, and Gradle 8.9. It creates a debug APK for testing, not a Play Store release. Configure `API_BASE_URL` and `API_TOKEN` in `android/app/build.gradle.kts` before building. Use a valid HTTPS endpoint for non-local testing; do not put a production secret in a public repository. The app reports its own app/device details and network state only.

## API
- `POST /api/events` — authenticated event ingest.
- `GET /api/events` — authenticated recent events.
- `GET /api/summary` — authenticated event counts.
- `GET /` — local dashboard UI.

## Demo checklist
- Start server.
- Start Windows agent.
- Install/open Android app and tap **Send security check**.
- View events in dashboard.
- Demonstrate a harmless file-change alert by watching a test folder (set `SPYX_WATCH_PATHS`).

## Limitations
This is a working educational MVP, not a commercial EDR or antivirus. Detection rules are heuristic and can produce false positives. Android app inventory and cross-app inspection are intentionally not attempted. Add TLS, per-device credentials, signed updates, access control, retention controls, and independent security review before any real deployment.
