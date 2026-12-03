package com.example.mensajes

import android.app.Notification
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
    }
}
