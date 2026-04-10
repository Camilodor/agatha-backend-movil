package com.example.Sox.devoluciones

import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import org.springframework.web.multipart.MultipartFile
import java.time.LocalDate
import java.time.LocalDateTime

@RestController
class ControllerDevoluciones {

    @Autowired
    lateinit var serviceDevoluciones: ServiceDevoluciones

    @GetMapping("/devoluciones")
    fun Listardevoluciones(): List<Devoluciones> = serviceDevoluciones.listarDevoluciones()

    @GetMapping("/devoluciones/{id}")
    fun obtenerdetalles(@PathVariable id: Int): Devoluciones? = serviceDevoluciones.Detalledevolucion(id)


    @PostMapping("/devoluciones", consumes = ["multipart/form-data"])
    fun creardevoluciones(
        @RequestParam("numero_remesa") numeroRemesa: String,
        @RequestParam("despachos_id")         despachosId: Int,
        @RequestParam("usuarios_id")          usuariosId: Int,
        @RequestParam("fecha_devolucion")     fechaDevolucion: String,
        @RequestParam("motivo_devolucion")    motivoDevolucion: String,
        @RequestParam("estado_devolucion")    estadoDevolucion: String,
        @RequestParam("observaciones",        required = false) observaciones: String?,
        @RequestParam("foto",                 required = false) foto: MultipartFile?
    ): ResponseEntity<Map<String, Any>> {

        val devolucion = Devoluciones(
            numero_remesa = numeroRemesa,
            despachos_id      = despachosId,
            usuarios_id       = usuariosId,
            fecha_devolucion  = if (fechaDevolucion.isBlank())
                LocalDate.now()
            else
                LocalDate.parse(fechaDevolucion),
            motivo_devolucion = motivoDevolucion,
            estado_devolucion = estadoDevolucion,
            observaciones     = observaciones
        )

        val result = serviceDevoluciones.Creardevoluciones(devolucion, foto)

        return if (result.exitoso) {
            ResponseEntity.ok(mapOf(
                "message"  to result.mensaje,
                "foto_url" to (result.fotoUrl ?: "")
            ))
        } else {
            ResponseEntity.internalServerError().body(mapOf(
                "message" to result.mensaje
            ))
        }
    }

    @PutMapping("/devoluciones/{id}")
    fun actualizarDevolucion(
        @PathVariable id: Int,
        @RequestBody devoluciones: Devoluciones
    ): String {
        val filas = serviceDevoluciones.actualizarDevolucion(id, devoluciones)
        return if (filas > 0) "Devolucion actualizada con éxito" else "No se encontró la Devolucion con id $id"
    }

    @DeleteMapping("/devoluciones/{id}")
    fun eliminardevoluciones(@PathVariable id: Int): String {
        val filas = serviceDevoluciones.EliminarDevolucion(id)
        return if (filas > 0) "Devolucion eliminada con éxito" else "No se encontró la Devolucion con id $id"
    }
}