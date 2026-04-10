package com.example.Sox.entregas

data class Entregas(
    val id: Int? = null,
    val numero_remesa: String,
    val despachos_id: Int,
    val usuarios_id: Int,
    val nombre_recibe: String,
    val numero_celular_recibe: String,
    val observaciones: String? = null,
    val fecha_entrega: String,
    val estado_entrega: String = "Pendiente",
    val foto_url: String? = null,          // ← nuevo campo
    val createdAt: String? = null,
    val updatedAt: String? = null
)