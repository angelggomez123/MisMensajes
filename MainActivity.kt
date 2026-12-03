package com.example.mensajes

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.webkit.JavascriptInterface
import android.webkit.WebView

class MainActivity : Activity() {

    private class Puente(private val ctx: Context) {
        private val prefs get() = ctx.getSharedPreferences("wa", Context.MODE_PRIVATE)

        @JavascriptInterface
        fun mensajes(): String = prefs.getString("msgs", "[]") ?: "[]"

        @JavascriptInterface
        fun borrar() { prefs.edit().putString("msgs", "[]").apply() }

        @JavascriptInterface
        fun permiso(): Boolean =
            Settings.Secure.getString(ctx.contentResolver, "enabled_notification_listeners")
                ?.contains(ctx.packageName) == true

        @JavascriptInterface
        fun abrirAjustes() {
            ctx.startActivity(
                Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Android 13+: permiso para que la app pueda avisarte
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        }
        val web = WebView(this)
        web.settings.javaScriptEnabled = true
        web.settings.domStorageEnabled = true
        web.addJavascriptInterface(Puente(applicationContext), "Android")
        // Deja sitio a las barras del sistema
        web.setOnApplyWindowInsetsListener { v, insets ->
            v.setPadding(0, insets.systemWindowInsetTop, 0, insets.systemWindowInsetBottom)
            insets
        }
        setContentView(web)
        web.loadUrl("file:///android_asset/index.html")
    }
}
