package com.example.mensajes

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import org.json.JSONArray
import org.json.JSONObject

class WaListener : NotificationListenerService() {

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (sbn.packageName != "com.whatsapp" && sbn.packageName != "com.whatsapp.w4b") return
        val n = sbn.notification
        // Ignora el resumen del grupo ("3 mensajes de 2 chats")
        if (n.flags and Notification.FLAG_GROUP_SUMMARY != 0) return

        val extras = n.extras
        val de = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString() ?: return
        val tx = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString() ?: return

        val prefs = getSharedPreferences("wa", MODE_PRIVATE)
        val actuales = JSONArray(prefs.getString("msgs", "[]"))

        // WhatsApp reenvía la misma notificación varias veces: evita duplicados seguidos
        if (actuales.length() > 0) {
            val ultimo = actuales.getJSONObject(0)
            if (ultimo.getString("de") == de && ultimo.getString("tx") == tx &&
                sbn.postTime - ultimo.getLong("t") < 3000
            ) return
        }

        val nuevo = JSONObject().put("de", de).put("tx", tx).put("t", sbn.postTime)
        val salida = JSONArray().put(nuevo)
        for (i in 0 until minOf(actuales.length(), 199)) salida.put(actuales.get(i))
        prefs.edit().putString("msgs", salida.toString()).apply()

        avisar(de, tx)
    }

    // Aviso propio de la app: sonido, vibración y mensaje en pantalla
    private fun avisar(de: String, tx: String) {
        val nm = getSystemService(NotificationManager::class.java)
        if (nm.getNotificationChannel("mensajes") == null) {
            nm.createNotificationChannel(
                NotificationChannel("mensajes", "Avisos de mensajes", NotificationManager.IMPORTANCE_HIGH)
            )
        }
        val abrir = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
        )
        val aviso = Notification.Builder(this, "mensajes")
            .setSmallIcon(android.R.drawable.sym_action_chat)
            .setContentTitle(de)
            .setContentText(tx)
            .setStyle(Notification.BigTextStyle().bigText(tx))
            .setContentIntent(abrir)
            .setAutoCancel(true)
            .build()
        nm.notify((System.currentTimeMillis() % Int.MAX_VALUE).toInt(), aviso)
    }
}
