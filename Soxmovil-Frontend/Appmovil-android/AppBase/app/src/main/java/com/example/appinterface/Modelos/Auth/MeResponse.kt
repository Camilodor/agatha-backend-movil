package com.example.appinterface.Modelos.Auth

data class MeResponse(
    val id: Int,
    val nombre_usuario: String,
    val nombres: String,
    val apellidos: String,
    val email: String,
    val celular: String,
    val direccion: String,
    val ciudad: String,
    val rol: String
)