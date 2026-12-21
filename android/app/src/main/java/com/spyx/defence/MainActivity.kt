package com.spyx.defence

import android.app.Activity
import android.os.Bundle
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.provider.Settings
import android.graphics.Color
import android.view.Gravity
import android.widget.Button
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

class MainActivity : Activity() {
    private lateinit var status: TextView
    private lateinit var consent: CheckBox
    private lateinit var sendButton: Button
    private lateinit var details: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(8, 15, 29)
        window.navigationBarColor = Color.rgb(8, 15, 29)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 30, 24, 24)
            setBackgroundColor(Color.rgb(8, 15, 29))
        }
        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 8, 0, 24)
        }

        val brand = TextView(this).apply {
            text = "SPY-X PRO"
            textSize = 29f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER_VERTICAL
        }
        val subtitle = TextView(this).apply {
            text = "ANDROID SECURITY RESEARCH"
            textSize = 12f
            letterSpacing = 0.16f
            setTextColor(Color.rgb(71, 190, 255))
            setPadding(0, 4, 0, 20)
        }
        val intro = TextView(this).apply {
            text = "Privacy-first device posture check"
            textSize = 19f
            setTextColor(Color.WHITE)
        }
        val explanation = TextView(this).apply {
            text = "Review basic information about this device and this app. Nothing is sent until you review the data and explicitly give consent."
            textSize = 14f
            setTextColor(Color.rgb(185, 198, 216))
            setPadding(0, 10, 0, 18)
        }
        details = TextView(this).apply {
            textSize = 13f
            setTextColor(Color.rgb(210, 222, 238))
            setPadding(16, 16, 16, 16)
            setBackgroundColor(Color.rgb(20, 32, 51))
        }
        val previewButton = Button(this).apply {
            text = "PREVIEW DEVICE CHECK"
            setOnClickListener { details.text = buildReport().toString(2) }
        }
        consent = CheckBox(this).apply {
            text = "I own or am authorised to test this device. I consent to sending the previewed security report to my configured server."
            textSize = 13f
            setTextColor(Color.WHITE)
            setPadding(0, 12, 0, 12)
            buttonTintList = android.content.res.ColorStateList.valueOf(Color.rgb(71, 190, 255))
        }
        status = TextView(this).apply {
            text = "Status: waiting for your review"
            textSize = 13f
            setTextColor(Color.rgb(185, 198, 216))
            setPadding(0, 14, 0, 8)
        }
        sendButton = Button(this).apply {
            text = "SEND CONSENTED REPORT"
            isEnabled = false
            setOnClickListener { if (consent.isChecked) sendReport() }
        }
        consent.setOnCheckedChangeListener { _, checked ->
            sendButton.isEnabled = checked
            status.text = if (checked) "Consent enabled. You can send the report." else "Status: waiting for your review"
        }

        content.addView(brand)
        content.addView(subtitle)
        content.addView(intro)
        content.addView(explanation)
        content.addView(previewButton)
        content.addView(details)
        content.addView(consent)
        content.addView(sendButton)
        content.addView(status)
        val footer = TextView(this).apply {
            text = "SPY-X PRO • Local-first • No hidden collection • No camera, microphone, messages, contacts or keystrokes"
            textSize = 11f
            setTextColor(Color.rgb(125, 145, 170))
            setPadding(0, 24, 0, 0)
        }
        content.addView(footer)
        scroll.addView(content)
        root.addView(scroll)
        setContentView(root)
        details.text = buildReport().toString(2)
    }

    private fun buildReport(): JSONObject {
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val caps = cm.activeNetwork?.let { cm.getNetworkCapabilities(it) }
        val transport = when {
            caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true -> "Wi-Fi"
            caps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true -> "Cellular"
            caps?.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) == true -> "Ethernet"
            else -> "Offline/Unknown"
        }
        val appInfo = packageManager.getPackageInfo(packageName, 0)
        val appFlags = applicationInfo.flags
        return JSONObject().apply {
            put("manufacturer", Build.MANUFACTURER)
            put("model", Build.MODEL)
            put("android_release", Build.VERSION.RELEASE)
            put("sdk_level", Build.VERSION.SDK_INT)
            put("app_package", packageName)
            put("app_version", appInfo.versionName ?: "unknown")
            put("network_transport", transport)
            put("developer_options_enabled", Settings.Global.getInt(contentResolver, Settings.Global.DEVELOPMENT_SETTINGS_ENABLED, 0) == 1)
            put("app_debuggable", (appFlags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0)
            put("report_scope", "This app and device metadata only")
        }
    }

    private fun sendReport() {
        if (!consent.isChecked) {
            status.text = "Consent is required before sending."
            return
        }
        if (BuildConfig.API_BASE_URL.contains("YOUR-HTTPS-SERVER") || BuildConfig.API_TOKEN.startsWith("REPLACE_")) {
            status.text = "Configure API_BASE_URL and API_TOKEN in app/build.gradle.kts before sending."
            return
        }
        val base = BuildConfig.API_BASE_URL.trimEnd('/')
        if (!base.startsWith("https://")) {
            status.text = "For safety, the server URL must use HTTPS."
            return
        }
        val report = buildReport()
        val payload = JSONObject().apply {
            put("device", "${Build.MANUFACTURER} ${Build.MODEL}".take(100))
            put("platform", "android")
            put("event_type", "android_security_posture")
            put("severity", "info")
            put("message", "User-consented Android security posture report")
            put("details", report)
        }
        sendButton.isEnabled = false
        status.text = "Sending the report you reviewed…"
        thread {
            var connection: HttpURLConnection? = null
            try {
                connection = URL("$base/api/events").openConnection() as HttpURLConnection
                connection.requestMethod = "POST"
                connection.connectTimeout = 10000
                connection.readTimeout = 10000
                connection.setRequestProperty("Authorization", "Bearer ${BuildConfig.API_TOKEN}")
                connection.setRequestProperty("Content-Type", "application/json")
                connection.doOutput = true
                connection.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
                val code = connection.responseCode
                runOnUiThread {
                    status.text = if (code in 200..299) "Report sent successfully (HTTP $code)." else "Server returned HTTP $code. Check server configuration."
                    sendButton.isEnabled = consent.isChecked
                }
            } catch (e: Exception) {
                runOnUiThread {
                    status.text = "Could not send report: ${e.message ?: "network error"}"
                    sendButton.isEnabled = consent.isChecked
                }
            } finally {
                connection?.disconnect()
            }
        }
    }
}
