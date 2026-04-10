package com.example.Sox.devoluciones

import java.time.LocalDate
import java.time.LocalDateTime

data class Devoluciones(
    val id: Int? = null,
    val numero_remesa: String,
    val despachos_id: Int,
    val usuarios_id: Int,
    val fecha_devolucion: LocalDate,
    val motivo_devolucion: String,
    val estado_devolucion: String,
    val observaciones: String? = null,
    val foto_url: String? = null,
    val createdAt: LocalDateTime? = null,
    val updatedAt: LocalDateTime? = null
)