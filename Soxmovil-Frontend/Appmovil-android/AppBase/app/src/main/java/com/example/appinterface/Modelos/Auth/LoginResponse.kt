package com.example.appinterface.Modelos.Auth



data class LoginResponse(
    val token: String,
    val email: String,
    val nombre_usuario: String,
    val nombres: String,
    val apellidos: String,
    val rol: String
)