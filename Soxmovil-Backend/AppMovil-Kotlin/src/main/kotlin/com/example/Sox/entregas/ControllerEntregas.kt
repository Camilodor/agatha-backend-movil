package com.example.Sox.entregas

import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import org.springframework.web.multipart.MultipartFile

@RestController
class ControllerEntregas {

    @Autowired
    lateinit var Serviceentregas: ServiceEntregas

    @GetMapping("/entregas")
    fun listarentregas(): List<Entregas> = Serviceentregas.Listarentregas()

    @GetMapping("/entregas/{id}")
    fun obtenerdetalle(@PathVariable id: Int): Entregas? = Serviceentregas.Detalleentrega(id)

    @PostMapping("/entregas", consumes = ["multipart/form-data"])
    fun crearEntregas(
        @RequestParam("numero_remesa")         numeroremesa: String,
        @RequestParam("despachos_id")          despachosId: Int,
        @RequestParam("usuarios_id")           usuariosId: Int,
        @RequestParam("nombre_recibe")         nombreRecibe: String,
        @RequestParam("numero_celular_recibe") numeroCelular: String,
        @RequestParam("fecha_entrega")         fechaEntrega: String,
        @RequestParam("estado_entrega",        defaultValue = "Pendiente") estadoEntrega: String,
        @RequestParam("observaciones",         required = false) observaciones: String?,
        @RequestParam("foto",                  required = false) foto: MultipartFile?
    ): ResponseEntity<Map<String, Any>> {

        val entrega = Entregas(
            numero_remesa        = numeroremesa,
            despachos_id          = despachosId,
            usuarios_id           = usuariosId,
            nombre_recibe         = nombreRecibe,
            numero_celular_recibe = numeroCelular,
            fecha_entrega         = fechaEntrega,
            estado_entrega        = estadoEntrega,
            observaciones         = observaciones
        )

        val result = Serviceentregas.Crearentregas(entrega, foto)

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

    @PutMapping("/entregas/{id}")
    fun actualizarEntrega(
        @PathVariable id: Int,
        @RequestBody entregas: Entregas
    ): String {
        val filas = Serviceentregas.Actualizarentrega(id, entregas)
        return if (filas > 0) "Entrega actualizada con éxito" else "No se encontró la entrega con id $id"
    }

    @DeleteMapping("/entregas/{id}")
    fun eliminarEntrega(@PathVariable id: Int): String {
        val filas = Serviceentregas.Eliminarentrega(id)
        return if (filas > 0) "Entrega eliminada con éxito" else "No se encontró la entrega con id $id"
    }
}