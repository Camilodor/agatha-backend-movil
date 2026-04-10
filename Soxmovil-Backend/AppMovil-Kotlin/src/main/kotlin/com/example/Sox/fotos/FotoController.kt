package com.example.Sox.fotos


import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import org.springframework.web.multipart.MultipartFile

@RestController
@RequestMapping("/fotos")
class FotoController {

    @Autowired
    lateinit var serviceFotos: ServiceFotos

    /**
     * POST /fotos/{entidad}/{id}
     * Sube o reemplaza la foto de una entidad
     *
     * Entidades válidas: entregas, devoluciones
     * Form-data: foto = archivo de imagen
     *
     * Ejemplos:
     *   POST /fotos/entregas/2
     *   POST /fotos/devoluciones/5
     */
    @PostMapping("/{entidad}/{id}")
    fun subirFoto(
        @PathVariable entidad: String,
        @PathVariable id: Int,
        @RequestParam("foto") foto: MultipartFile
    ): ResponseEntity<Map<String, Any>> {

        // Validar entidad
        if (entidad !in listOf("entregas", "devoluciones")) {
            return ResponseEntity.badRequest().body(mapOf(
                "message" to "Entidad '$entidad' no válida. Use: entregas, devoluciones"
            ))
        }

        // Validar que el archivo sea imagen
        val tiposPermitidos = listOf("image/jpeg", "image/jpg", "image/png", "image/webp")
        if (foto.contentType !in tiposPermitidos) {
            return ResponseEntity.badRequest().body(mapOf(
                "message" to "Tipo de archivo no permitido. Use: jpg, jpeg, png, webp"
            ))
        }

        // Validar tamaño máximo 5MB
        if (foto.size > 5 * 1024 * 1024) {
            return ResponseEntity.badRequest().body(mapOf(
                "message" to "La imagen no puede superar 5MB"
            ))
        }

        return try {
            val fotoUrl = serviceFotos.subirFoto(entidad, id, foto)
            ResponseEntity.ok(mapOf(
                "message"  to "Foto subida correctamente",
                "entidad"  to entidad,
                "id"       to id,
                "foto_url" to fotoUrl
            ))
        } catch (e: IllegalArgumentException) {
            ResponseEntity.status(404).body(mapOf("message" to (e.message ?: "No encontrado")))
        } catch (e: Exception) {
            ResponseEntity.internalServerError().body(mapOf("message" to "Error al subir la foto: ${e.message}"))
        }
    }

    /**
     * DELETE /fotos/{entidad}/{id}
     * Elimina la foto de una entidad
     */
    @DeleteMapping("/{entidad}/{id}")
    fun eliminarFoto(
        @PathVariable entidad: String,
        @PathVariable id: Int
    ): ResponseEntity<Map<String, Any>> {

        if (entidad !in listOf("entregas", "devoluciones")) {
            return ResponseEntity.badRequest().body(mapOf(
                "message" to "Entidad '$entidad' no válida."
            ))
        }

        return try {
            serviceFotos.eliminarFoto(entidad, id)
            ResponseEntity.ok(mapOf("message" to "Foto eliminada correctamente"))
        } catch (e: IllegalArgumentException) {
            ResponseEntity.status(404).body(mapOf("message" to (e.message ?: "No encontrado")))
        } catch (e: Exception) {
            ResponseEntity.internalServerError().body(mapOf("message" to "Error al eliminar la foto: ${e.message}"))
        }
    }
}