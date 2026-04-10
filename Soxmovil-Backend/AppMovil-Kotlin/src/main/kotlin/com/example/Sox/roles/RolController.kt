package com.example.Sox.roles


import org.springframework.beans.factory.annotation.Autowired
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RestController


@RestController
class RolController {

    @Autowired
    lateinit var rolService: RolService

    @GetMapping("/roles")
    fun obtenerroles(): List<roles> = rolService.obtenerRoles()

    // SHOW → GET /roles/{id}
    @GetMapping("/roles/{id}")
    fun obtenerRol(@PathVariable id: Int): roles? =
        rolService.obtenerRolPorId(id)
}