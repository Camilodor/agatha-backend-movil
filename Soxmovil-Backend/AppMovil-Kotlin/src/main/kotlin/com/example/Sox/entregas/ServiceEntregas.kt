package com.example.Sox.entregas

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.beans.factory.annotation.Value
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Service
import org.springframework.web.multipart.MultipartFile

@Service
class ServiceEntregas {

    @Autowired
    lateinit var jdbcTemplate: JdbcTemplate


    @Value("\${app.laravel-url:http://172.20.10.3:8000}")
    lateinit var laravelUrl: String



    @Value("\${app.laravel-token:}")
    lateinit var laravelToken: String

    private val httpClient = OkHttpClient()

    fun Listarentregas(): List<Entregas> {
        val sql = "SELECT * FROM entregas"
        return jdbcTemplate.query(sql) { rs, _ ->
            Entregas(
                id                     = rs.getInt("id"),
                numero_remesa          = rs.getString("mercancias_id").toString(),
                despachos_id           = rs.getInt("despachos_id"),
                usuarios_id            = rs.getInt("usuarios_id"),
                nombre_recibe          = rs.getString("nombre_recibe"),
                numero_celular_recibe  = rs.getString("numero_celular_recibe"),
                observaciones          = rs.getString("observaciones"),
                fecha_entrega          = rs.getString("fecha_entrega"),
                estado_entrega         = rs.getString("estado_entrega") ?: "Pendiente",
                foto_url               = rs.getString("foto_url"),
                createdAt              = rs.getTimestamp("created_at")?.toLocalDateTime().toString(),
                updatedAt              = rs.getTimestamp("updated_at")?.toLocalDateTime().toString()
            )
        }
    }

    fun Detalleentrega(id: Int): Entregas? {
        val sql = "SELECT * FROM entregas WHERE id = ?"
        return jdbcTemplate.query(sql, arrayOf(id)) { rs, _ ->
            Entregas(
                id                     = rs.getInt("id"),
                numero_remesa          = rs.getString("mercancias_id"),
                despachos_id           = rs.getInt("despachos_id"),
                usuarios_id            = rs.getInt("usuarios_id"),
                nombre_recibe          = rs.getString("nombre_recibe"),
                numero_celular_recibe  = rs.getString("numero_celular_recibe"),
                observaciones          = rs.getString("observaciones"),
                fecha_entrega          = rs.getString("fecha_entrega"),
                estado_entrega         = rs.getString("estado_entrega") ?: "Pendiente",
                foto_url               = rs.getString("foto_url"),
                createdAt              = rs.getTimestamp("created_at")?.toLocalDateTime().toString(),
                updatedAt              = rs.getTimestamp("updated_at")?.toLocalDateTime().toString()
            )
        }.firstOrNull()
    }


    fun Crearentregas(entrega: Entregas, foto: MultipartFile?): CrearEntregaResult {

        // ── Paso 1: crear la entrega en Laravel via JSON ──────────
        val jsonBody = buildJsonEntrega(entrega)
        val requestBody = jsonBody.toRequestBody("application/json".toMediaType())

        val crearRequest = Request.Builder()
            .url("$laravelUrl/api/entregas")
            .post(requestBody)
            .addHeader("Authorization", laravelToken)
            .addHeader("Accept", "application/json")
            .build()

        val crearResponse = httpClient.newCall(crearRequest).execute()
        val crearBody     = crearResponse.body?.string() ?: ""

        if (!crearResponse.isSuccessful) {
            println(">>> RESPUESTA LARAVEL: $crearBody")
            return CrearEntregaResult(
                exitoso  = false,
                mensaje  = "Error al crear entrega en Laravel: ${crearResponse.code} — $crearBody",
                fotoUrl  = null
            )
        }

        // Extraer el ID de la entrega creada del JSON de respuesta
        val entregaId = extraerIdDelJson(crearBody)
            ?: return CrearEntregaResult(
                exitoso = false,
                mensaje = "Entrega creada pero no se pudo obtener el ID para subir la foto",
                fotoUrl = null
            )

        if (foto == null || foto.isEmpty) {
            return CrearEntregaResult(exitoso = true, mensaje = "Entrega creada sin foto", fotoUrl = null)
        }

        val fotoUrl = subirFotoALaravel("entregas", entregaId, foto)

        return CrearEntregaResult(
            exitoso = true,
            mensaje = "Entrega creada con foto",
            fotoUrl = fotoUrl
        )
    }

    fun Actualizarentrega(id: Int, entrega: Entregas): Int {
        val sql = """
            UPDATE entregas SET
                mercancias_id = ?, despachos_id = ?, usuarios_id = ?,
                nombre_recibe = ?, numero_celular_recibe = ?, observaciones = ?,
                fecha_entrega = ?, estado_entrega = ?
            WHERE id = ?
        """.trimIndent()
        return jdbcTemplate.update(
            sql,
            entrega.numero_remesa.toIntOrNull() ?: 0,
            entrega.despachos_id,
            entrega.usuarios_id,
            entrega.nombre_recibe,
            entrega.numero_celular_recibe,
            entrega.observaciones,
            entrega.fecha_entrega,
            entrega.estado_entrega,
            id
        )
    }

    fun Eliminarentrega(id: Int): Int {
        return jdbcTemplate.update("DELETE FROM entregas WHERE id = ?", id)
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
                // Extraer foto_url del JSON: {"foto_url":"http://..."}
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

    /** Construye el JSON para crear/actualizar una entrega */
    private fun buildJsonEntrega(e: Entregas): String = """
        {
          "numero_remesa": "${e.numero_remesa}",
          "despachos_id": ${e.despachos_id},
          "usuarios_id": ${e.usuarios_id},
          "nombre_recibe": "${e.nombre_recibe}",
          "numero_celular_recibe": "${e.numero_celular_recibe}",
          "observaciones": ${if (e.observaciones != null) "\"${e.observaciones}\"" else "null"},
          "fecha_entrega": "${e.fecha_entrega}",
          "estado_entrega": "${e.estado_entrega}"
        }
    """.trimIndent()


    private fun extraerIdDelJson(json: String): Int? {

        val regex = Regex(""""id"\s*:\s*(\d+)""")
        return regex.find(json)?.groupValues?.get(1)?.toIntOrNull()
    }


    private fun extraerCampoString(json: String, campo: String): String? {
        val regex = Regex(""""$campo"\s*:\s*"([^"]+)"""")
        return regex.find(json)?.groupValues?.get(1)
    }
}

data class CrearEntregaResult(
    val exitoso: Boolean,
    val mensaje: String,
    val fotoUrl: String?
)