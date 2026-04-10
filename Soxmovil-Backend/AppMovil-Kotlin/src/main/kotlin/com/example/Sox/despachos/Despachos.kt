package com.example.Sox.despachos

import java.time.LocalDateTime

data class Despachos(
    val id: Int? = null,
    val vehiculos_id: Int?,
    val usuarios_id: Int?,
    val tipo_pago_id: Int?,
    val fecha_despacho: LocalDateTime,
    val negociacion: Double,
    val anticipo: Double,
    val saldo: Double,
    val observaciones_mer: String? = null,
    val qr_url: String? = null,
    val createdAt: LocalDateTime? = null,
    val updatedAt: LocalDateTime? = null
)