package com.example.appinterface.Modelos.Despachos

import java.io.Serializable

data class Despachos (
    val id: Int? = null,
    val vehiculos_id: Int,
    val usuarios_id: Int,
    val tipo_pago_id: Int,
    val fecha_despacho: String,
    val negociacion: Double,
    val anticipo: Double,
    val saldo: Double,
    val observaciones_mer: String? = null
) : Serializable