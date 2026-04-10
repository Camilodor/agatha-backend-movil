package com.example.Sox.fotos

import org.springframework.beans.factory.annotation.Autowired
import org.springframework.beans.factory.annotation.Value
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Service
import org.springframework.web.multipart.MultipartFile
import java.io.File
import java.nio.file.Files
import java.nio.file.Paths

@Service
class ServiceFotos {

    @Autowired
    lateinit var jdbcTemplate: JdbcTemplate

    /**
     * URL base pública del servidor móvil
     * Configura en application.properties:
     *   app.base-url=http://192.168.1.100:8080
     *
     * En producción cambiar a la IP/dominio real del servidor
     */
    @Value("\${app.base-url:http://localhost:8080}")
    lateinit var baseUrl: String

    /**
     * Directorio raíz donde se guardan las fotos
     * Configura en application.properties:
     *   app.upload-dir=uploads
     *
     * Las fotos quedan en: uploads/fotos/{entidad}/{nombre_archivo}
     */
    @Value("\${app.upload-dir:uploads}")
    lateinit var uploadDir: String

    // ─────────────────────────────────────────────
    // Subir o reemplazar foto
    // ─────────────────────────────────────────────
    fun subirFoto(entidad: String, id: Int, foto: MultipartFile): String {

        // 1. Verificar que el registro existe y obtener foto_url actual
        val fotoUrlActual = obtenerFotoUrl(entidad, id)
            ?: throw IllegalArgumentException("${entidad.replaceFirstChar { it.uppercase() }} con id $id no encontrado")

        // 2. Si ya tiene foto → borrar el archivo anterior
        if (fotoUrlActual.isNotEmpty()) {
            eliminarArchivoAnterior(fotoUrlActual)
        }

        // 3. Crear directorio si no existe: uploads/fotos/{entidad}/
        val carpeta = Paths.get(uploadDir, "fotos", entidad)
        Files.createDirectories(carpeta)

        // 4. Generar nombre único: timestamp_nombreoriginal
        val nombreArchivo = "${System.currentTimeMillis()}_${foto.originalFilename?.replace(" ", "_") ?: "foto.jpg"}"
        val rutaArchivo   = carpeta.resolve(nombreArchivo)

        // 5. Guardar el archivo en disco
        foto.transferTo(rutaArchivo.toFile())

        // 6. Construir URL pública
        val fotoUrl = "$baseUrl/storage/fotos/$entidad/$nombreArchivo"

        // 7. Actualizar foto_url en la base de datos
        actualizarFotoUrl(entidad, id, fotoUrl)

        return fotoUrl
    }

    // ─────────────────────────────────────────────
    // Eliminar foto
    // ─────────────────────────────────────────────
    fun eliminarFoto(entidad: String, id: Int) {

        val fotoUrl = obtenerFotoUrl(entidad, id)
            ?: throw IllegalArgumentException("${entidad.replaceFirstChar { it.uppercase() }} con id $id no encontrado")

        if (fotoUrl.isEmpty()) {
            throw IllegalArgumentException("Este registro no tiene foto registrada")
        }

        // Eliminar archivo del disco
        eliminarArchivoAnterior(fotoUrl)

        // Limpiar foto_url en BD
        actualizarFotoUrl(entidad, id, null)
    }

    // ─────────────────────────────────────────────
    // Servir archivos estáticos desde /storage/...
    // Spring Boot necesita que la carpeta "uploads"
    // esté mapeada como recurso estático.
    // Ver configuracion en WebConfig.kt
    // ─────────────────────────────────────────────

    // ─────────────────────────────────────────────
    // Helpers privados
    // ─────────────────────────────────────────────

    /**
     * Obtiene la foto_url actual del registro.
     * Devuelve null si el registro no existe.
     * Devuelve "" si existe pero no tiene foto.
     */
    private fun obtenerFotoUrl(entidad: String, id: Int): String? {
        val tabla = when (entidad) {
            "entregas"     -> "entregas"
            "devoluciones" -> "devoluciones"
            else           -> return null
        }
        return try {
            jdbcTemplate.queryForObject(
                "SELECT COALESCE(foto_url, '') FROM $tabla WHERE id = ?",
                String::class.java,
                id
            )
        } catch (e: Exception) {
            null // registro no encontrado
        }
    }

    /**
     * Actualiza el campo foto_url en la tabla correspondiente
     */
    private fun actualizarFotoUrl(entidad: String, id: Int, url: String?) {
        val tabla = when (entidad) {
            "entregas"     -> "entregas"
            "devoluciones" -> "devoluciones"
            else           -> return
        }
        jdbcTemplate.update("UPDATE $tabla SET foto_url = ? WHERE id = ?", url, id)
    }

    /**
     * Elimina el archivo físico a partir de la URL guardada en BD.
     * La URL tiene formato: http://host:puerto/storage/fotos/entregas/archivo.jpg
     * La ruta física es:    uploads/fotos/entregas/archivo.jpg
     */
    private fun eliminarArchivoAnterior(fotoUrl: String) {
        try {
            // Extraer la parte después de "/storage/"
            val idx = fotoUrl.indexOf("/storage/")
            if (idx == -1) return

            val rutaRelativa = fotoUrl.substring(idx + "/storage/".length)
            val archivo      = File(uploadDir, rutaRelativa)

            if (archivo.exists()) archivo.delete()
        } catch (e: Exception) {
            // No lanzar excepción si no se puede borrar el archivo anterior
            println("Advertencia: no se pudo eliminar el archivo anterior: ${e.message}")
        }
    }
}