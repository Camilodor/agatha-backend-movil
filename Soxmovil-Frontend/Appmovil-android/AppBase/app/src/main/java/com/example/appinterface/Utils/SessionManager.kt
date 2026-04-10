package com.example.appinterface.Utils

import android.content.Context

class SessionManager(context: Context) {

    private val prefs = context.getSharedPreferences("session", Context.MODE_PRIVATE)

    fun guardarSesion(token: String, rol: String, nombres: String, email: String) {
        prefs.edit()
            .putString("token", token)
            .putString("rol", rol)
            .putString("nombres", nombres)
            .putString("email", email)
            .apply()
    }

    fun getToken(): String? = prefs.getString("token", null)
    fun getRol(): String? = prefs.getString("rol", null)
    fun getNombres(): String? = prefs.getString("nombres", null)
    fun getEmail(): String? = prefs.getString("email", null)

    fun cerrarSesion() = prefs.edit().clear().apply()

    fun haySession(): Boolean = getToken() != null
}