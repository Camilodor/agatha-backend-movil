package com.example.Sox.despachos

import org.springframework.beans.factory.annotation.Autowired
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Service

@Service
class ServiceDespachos {

    @Autowired
    lateinit var jdbcTemplate: JdbcTemplate

    fun Listardespachos(): List<Despachos> {

        val sql = "SELECT * FROM despachos"

        return jdbcTemplate.query(sql) { rs, _ ->
            Despachos(
                id = rs.getInt("id"),
                vehiculos_id = rs.getObject("vehiculos_id") as Int?,
                usuarios_id = rs.getObject("usuarios_id") as Int?,
                tipo_pago_id = rs.getObject("tipo_pago_id") as Int?,
                fecha_despacho = rs.getTimestamp("fecha_despacho").toLocalDateTime(),
                negociacion = rs.getDouble("negociacion"),
                anticipo = rs.getDouble("anticipo"),
                saldo = rs.getDouble("saldo"),
                observaciones_mer = rs.getString("observaciones_mer"),
                qr_url = rs.getString("qr_url"),
                createdAt = rs.getTimestamp("created_at")?.toLocalDateTime(),
                updatedAt = rs.getTimestamp("updated_at")?.toLocalDateTime()
            )
        }
    }

    fun Detalleddespachos(id: Int): Despachos? {

        val sql = "SELECT * FROM despachos WHERE id = ?"

        return jdbcTemplate.query(sql, arrayOf(id)) { rs, _ ->
            Despachos(
                id = rs.getInt("id"),
                vehiculos_id = rs.getObject("vehiculos_id") as Int?,
                usuarios_id = rs.getObject("usuarios_id") as Int?,
                tipo_pago_id = rs.getObject("tipo_pago_id") as Int?,
                fecha_despacho = rs.getTimestamp("fecha_despacho").toLocalDateTime(),
                negociacion = rs.getDouble("negociacion"),
                anticipo = rs.getDouble("anticipo"),
                saldo = rs.getDouble("saldo"),
                observaciones_mer = rs.getString("observaciones_mer"),
                qr_url = rs.getString("qr_url"),
                createdAt = rs.getTimestamp("created_at")?.toLocalDateTime(),
                updatedAt = rs.getTimestamp("updated_at")?.toLocalDateTime()
            )
        }.firstOrNull()
    }
}