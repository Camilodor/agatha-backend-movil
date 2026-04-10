package com.example.appinterface.Modelos.Auth

data class LoginRequest(
    val login: String,      // email O nombre_usuario
    val contrasena: String
)