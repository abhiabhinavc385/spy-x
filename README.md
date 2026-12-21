# SPY-X PRO — Consent-Based Android Cybersecurity Research

SPY-X PRO is an educational mobile security posture reporter. It is not spyware, an exploit framework, or a covert monitoring tool.

## Android app capabilities

- Shows the device manufacturer, model, Android release and SDK level.
- Reports this app's package and version.
- Reports the active network transport (Wi-Fi, cellular, Ethernet or offline).
- Reports whether Android developer options are enabled and whether this build is debuggable.
- Displays the report locally before transmission.
- Requires an explicit user consent checkbox and a deliberate send-button tap.
- Sends only the reviewed report to the configured HTTPS endpoint.

The Android app does not request camera, microphone, location, contacts, SMS, call-log, accessibility, notification-listener or device-admin access. It does not collect messages, passwords, keystrokes, screenshots, browser contents, private files or data belonging to other apps.

## Repository layout

- `android/`: native Kotlin Android app.
- `server/`: FastAPI + SQLite event receiver and dashboard API.
- `dashboard/`: browser dashboard.
- `windows-agent/`: separate opt-in Windows endpoint inventory demo.
- `.github/workflows/android-apk.yml`: Android debug APK build.

## Build an Android APK with GitHub Actions

1. Open [Actions](https://github.com/abhiabhinavc385/spy-x/actions).
2. Select **Build SPY-X Android APK**.
3. Open the latest run and wait for the build to finish.
4. Under **Artifacts**, download `spy-x-debug-apk`.
5. Extract the ZIP. The APK is `app-debug.apk`.
6. Transfer it to your own Android device, allow installation from that source if Android asks, and install it.

The workflow uses Java 17, Android SDK 35 and Gradle 8.9. This is a debug APK for testing, not a Play Store-signed release.

## Configure the API

Before building an APK that sends reports, edit `android/app/build.gradle.kts`:

- Set `API_BASE_URL` to your server's HTTPS base URL (without a trailing slash).
- Set `API_TOKEN` to a test bearer token accepted by your server.

The committed values are placeholders. **Do not put a production token in this public repository or distribute an APK containing a shared production secret.** A token embedded in an APK can be extracted. For real deployments, use per-device credentials and a secure enrolment flow.

If you only want to inspect the local report, you do not need to configure the API. The app will display the report without sending it.

## Run the FastAPI server locally

1. Install Python 3.10 or newer.
2. Open a terminal in `server/`.
3. Create and activate a virtual environment.
4. Install dependencies with `pip install -r requirements.txt`.
5. Set a long random demo token in `SPYX_API_TOKEN`.
6. Start the API using `uvicorn app:app --host 127.0.0.1 --port 8000`.
7. Open `http://127.0.0.1:8000/` for the local dashboard.

For a phone-to-PC LAN demo, configure a trusted private network and an HTTPS endpoint. The Android app intentionally rejects plain HTTP. Do not expose the development server directly to the public internet.

## Android build locally

From the repository root:

```bash
cd android
gradle --no-daemon :app:assembleDebug
```

The output is:

```
android/app/build/outputs/apk/debug/app-debug.apk
```

## API

- `POST /api/events` — authenticated event ingest.
- `GET /api/events` — authenticated recent events.
- `GET /api/summary` — authenticated event counts.
- `GET /` — dashboard UI.

## Research boundaries

Use only devices you own or are explicitly authorised to test. Android's app sandbox is respected. No stealth, persistence tricks, privilege escalation, exploit delivery, covert recording, interception or collection from third-party apps is included.

This is an educational MVP, not a commercial EDR or antivirus product. Device posture signals are limited and are not proof that a device is malware-free. Use TLS, unique credentials, access controls, retention limits, signed release builds and independent security review before broader deployment.
