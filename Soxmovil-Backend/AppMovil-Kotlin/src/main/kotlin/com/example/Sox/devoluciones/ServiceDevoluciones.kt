package com.example.Sox.devoluciones

import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.beans.factory.annotation.Value
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Service
import org.springframework.web.multipart.MultipartFile
import java.time.LocalDate
import java.time.LocalDateTime

@Service
class ServiceDevoluciones {

    @Autowired
    lateinit var jdbcTemplate: JdbcTemplate

    @Value("\${app.laravel-url:http://172.20.10.3:8000}")
    lateinit var laravelUrl: String

    @Value("\${app.laravel-token:}")
    lateinit var laravelToken: String

    private val httpClient = OkHttpClient()

    fun listarDevoluciones(): List<Devoluciones> {
        val sql = "SELECT * FROM devoluciones"
        return jdbcTemplate.query(sql) { rs, _ ->
            Devoluciones(
                id                 = rs.getInt("id"),
                numero_remesa          = rs.getString("mercancias_id"),
                despachos_id       = rs.getInt("despachos_id"),
                usuarios_id        = rs.getInt("usuarios_id"),
                fecha_devolucion = rs.getDate("fecha_devolucion")?.toLocalDate()
                    ?: LocalDate.now(),
                motivo_devolucion  = rs.getString("motivo_devolucion"),
                estado_devolucion  = rs.getString("estado_devolucion"),
                observaciones      = rs.getString("observaciones"),
                foto_url           = rs.getString("foto_url"),
                createdAt          = rs.getTimestamp("created_at")?.toLocalDateTime(),
                updatedAt          = rs.getTimestamp("updated_at")?.toLocalDateTime()
            )
        }
    }

    fun Detalledevolucion(id: Int): Devoluciones? {
        val sql = "SELECT * FROM devoluciones WHERE id = ?"
        return jdbcTemplate.query(sql, arrayOf(id)) { rs, _ ->
            Devoluciones(
                id                 = rs.getInt("id"),
                numero_remesa          = rs.getString("mercancias_id"),
                despachos_id       = rs.getInt("despachos_id"),
                usuarios_id        = rs.getInt("usuarios_id"),
                fecha_devolucion = rs.getDate("fecha_devolucion")?.toLocalDate()
                    ?: LocalDate.now(),
                motivo_devolucion  = rs.getString("motivo_devolucion"),
                estado_devolucion  = rs.getString("estado_devolucion"),
                observaciones      = rs.getString("observaciones"),
                foto_url           = rs.getString("foto_url"),
                createdAt          = rs.getTimestamp("created_at")?.toLocalDateTime(),
                updatedAt          = rs.getTimestamp("updated_at")?.toLocalDateTime()
            )
        }.firstOrNull()
    }


    fun Creardevoluciones(devolucion: Devoluciones, foto: MultipartFile?): CrearDevolucionResult {
        val jsonBody    = buildJsonDevolucion(devolucion)
        val requestBody = jsonBody.toRequestBody("application/json".toMediaType())

        val crearRequest = Request.Builder()
            .url("$laravelUrl/api/devoluciones")
            .post(requestBody)
            .addHeader("Authorization", laravelToken)
            .addHeader("Accept", "application/json")
            .build()

        val crearResponse = httpClient.newCall(crearRequest).execute()
        val crearBody     = crearResponse.body?.string() ?: ""

        if (!crearResponse.isSuccessful) {
            return CrearDevolucionResult(
                exitoso = false,
                mensaje = "Error al crear devolución en Laravel: ${crearResponse.code} — $crearBody",
                fotoUrl = null
            )
        }

        val devolucionId = extraerIdDelJson(crearBody)
            ?: return CrearDevolucionResult(
                exitoso = false,
                mensaje = "Devolución creada pero no se pudo obtener el ID para subir la foto",
                fotoUrl = null
            )

        if (foto == null || foto.isEmpty) {
            return CrearDevolucionResult(exitoso = true, mensaje = "Devolución creada sin foto", fotoUrl = null)
        }

        val fotoUrl = subirFotoALaravel("devoluciones", devolucionId, foto)

        return CrearDevolucionResult(
            exitoso = true,
            mensaje = "Devolución creada con foto",
            fotoUrl = fotoUrl
        )
    }

    fun actualizarDevolucion(id: Int, devolucion: Devoluciones): Int {
        val sql = """
            UPDATE devoluciones SET
                mercancias_id = ?, despachos_id = ?, usuarios_id = ?,
                fecha_devolucion = ?, motivo_devolucion = ?, estado_devolucion = ?, observaciones = ?
            WHERE id = ?
        """.trimIndent()
        return jdbcTemplate.update(
            sql,
            devolucion.numero_remesa.toIntOrNull() ?: 0,
            devolucion.despachos_id,
            devolucion.usuarios_id,
            devolucion.fecha_devolucion,
            devolucion.motivo_devolucion,
            devolucion.estado_devolucion,
            devolucion.observaciones,
            id
        )
    }

    fun EliminarDevolucion(id: Int): Int {
        return jdbcTemplate.update("DELETE FROM devoluciones WHERE id = ?", id)
    }


    private fun subirFotoALaravel(entidad: String, id: Int, foto: MultipartFile): String? {
        return try {
            val multipart = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart(
                    "foto",
                    foto.originalFilename ?: "foto.jpg",
                    foto.bytes.toRequestBody(foto.contentType?.toMediaType())
                )
                .build()

            val fotoRequest = Request.Builder()
                .url("$laravelUrl/api/fotos/$entidad/$id")
                .post(multipart)
                .addHeader("Authorization", laravelToken)
                .addHeader("Accept", "application/json")
                .build()

            val fotoResponse = httpClient.newCall(fotoRequest).execute()
            val fotoBody     = fotoResponse.body?.string() ?: ""

            if (fotoResponse.isSuccessful) {
                extraerCampoString(fotoBody, "foto_url")
            } else {
                println("Advertencia: foto no subida a Laravel: ${fotoResponse.code} — $fotoBody")
                null
            }
        } catch (e: Exception) {
            println("Advertencia: error al subir foto a Laravel: ${e.message}")
            null
        }
    }

    private fun buildJsonDevolucion(d: Devoluciones): String = """
{
  "numero_remesa": "${d.numero_remesa}",
  "despachos_id": ${d.despachos_id},
  "fecha_devolucion": "${d.fecha_devolucion}",
  "motivo_devolucion": "${d.motivo_devolucion}",
  "estado_devolucion": "${d.estado_devolucion}",
  "observaciones": ${if (d.observaciones != null) "\"${d.observaciones}\"" else "null"}
}
"""

    private fun extraerIdDelJson(json: String): Int? {
        val regex = Regex(""""id"\s*:\s*(\d+)""")
        return regex.find(json)?.groupValues?.get(1)?.toIntOrNull()
    }

    private fun extraerCampoString(json: String, campo: String): String? {
        val regex = Regex(""""$campo"\s*:\s*"([^"]+)"""")
        return regex.find(json)?.groupValues?.get(1)
    }
}

data class CrearDevolucionResult(
    val exitoso: Boolean,
    val mensaje: String,
    val fotoUrl: String?
)