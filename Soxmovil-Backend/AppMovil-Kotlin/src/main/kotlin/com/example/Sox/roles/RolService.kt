package com.example.Sox.roles

import com.example.Sox.usuarios.Usuarios
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Service

@Service
class RolService {

    @Autowired

    lateinit var jdbcTemplate: JdbcTemplate


    fun obtenerRoles(): List<roles> {
        val sql = "SELECT * FROM tiposrol"
        return jdbcTemplate.query(sql) { rs, _ ->
            roles(
                id = rs.getInt("id"),
                nombre = rs.getString("nombre")
            )
        }
    }

    fun obtenerRolPorId(id: Int): roles? {
        val sql = "SELECT * FROM tiposrol WHERE id = ?"
        return jdbcTemplate.query(sql, arrayOf(id)) { rs, _ ->
            roles(
                id = rs.getInt("id"),
                nombre = rs.getString("nombre")
            )
        }.firstOrNull()

    }



}