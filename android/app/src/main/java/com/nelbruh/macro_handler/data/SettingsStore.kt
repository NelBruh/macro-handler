package com.nelbruh.macro_handler.data

import android.content.Context

data class ServerSettings(val host: String, val port: String, val token: String) {
    val baseUrl get() = "http://$host:$port"
}

class SettingsStore(context: Context) {

    private val prefs = context.getSharedPreferences("server", Context.MODE_PRIVATE)

    fun load(): ServerSettings? {
        val host = prefs.getString("host", null) ?: return null
        val port = prefs.getString("port", null) ?: return null
        val token = prefs.getString("token", null) ?: return null
        return ServerSettings(host, port, token)
    }

    fun save(settings: ServerSettings) {
        prefs.edit()
            .putString("host", settings.host)
            .putString("port", settings.port)
            .putString("token", settings.token)
            .apply()
    }
}
