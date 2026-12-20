package com.spyx.defence

import android.app.Activity
import android.os.Bundle
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.graphics.Color
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

class MainActivity : Activity() {
    private lateinit var status: TextView
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val layout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(36, 60, 36, 30); setBackgroundColor(Color.rgb(10,18,32)) }
        val title = TextView(this).apply { text = "🛡 SPY-X DEFENCE"; textSize = 25f; setTextColor(Color.WHITE) }
        status = TextView(this).apply { text = "This app checks its own security posture and network state."; textSize = 16f; setTextColor(Color.LTGRAY); setPadding(0,30,0,30) }
        val button = Button(this).apply { text = "SEND SECURITY CHECK"; setOnClickListener { sendCheck() } }
        layout.addView(title); layout.addView(status); layout.addView(button); setContentView(layout)
    }
    private fun sendCheck() {
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val net = cm.activeNetwork
        val caps = net?.let { cm.getNetworkCapabilities(it) }
        val transport = when {
            caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true -> "Wi-Fi"
            caps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true -> "Cellular"
            caps?.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) == true -> "Ethernet"
            else -> "Offline/Unknown"
        }
        val details = JSONObject().apply {
            put("manufacturer", Build.MANUFACTURER); put("model", Build.MODEL)
            put("android_release", Build.VERSION.RELEASE); put("sdk", Build.VERSION.SDK_INT)
            put("app_package", packageName); put("network_transport", transport)
            put("developer_options_enabled", Settings.Global.getInt(contentResolver, Settings.Global.DEVELOPMENT_SETTINGS_ENABLED, 0) == 1)
            put("debuggable_build", (applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0)
        }
        status.text = "Sending security check…"
        thread {
            try {
                val body = JSONObject().apply {
                    put("device", "${Build.MANUFACTURER} ${Build.MODEL}".take(100))
                    put("platform", "android"); put("event_type", "android_security_check")
                    put("severity", "info"); put("message", "Android device security check reported")
                    put("details", details)
                }.toString()
                val conn = URL(BuildConfig.API_BASE_URL.trimEnd('/') + "/api/events").openConnection() as HttpURLConnection
                conn.requestMethod = "POST"; conn.connectTimeout = 8000; conn.readTimeout = 8000
                conn.setRequestProperty("Authorization", "Bearer ${BuildConfig.API_TOKEN}")
                conn.setRequestProperty("Content-Type", "application/json"); conn.doOutput = true
                conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
                val code = conn.responseCode; conn.disconnect()
                runOnUiThread { status.text = if (code in 200..299) "Security check sent successfully. Network: $transport" else "Server returned HTTP $code. Check API settings." }
            } catch (e: Exception) { runOnUiThread { status.text = "Connection failed: ${e.message}" } }
        }
    }
}
