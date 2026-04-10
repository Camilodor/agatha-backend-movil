package com.example.Sox.LoginRequest.kt

import com.example.Sox.security.JwtUtil

import com.example.Sox.roles.RolService
import com.example.Sox.usuarios.UsuarioService.UsuarioService
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/auth")
class AuthController {

    @Autowired lateinit var usuarioService: UsuarioService
    @Autowired lateinit var rolService: RolService
    @Autowired lateinit var jwtUtil: JwtUtil
    @Autowired lateinit var passwordEncoder: PasswordEncoder


    @PostMapping("/login")
    fun login(@RequestBody request: LoginRequest): ResponseEntity<*> {


        val usuario = usuarioService.buscarPorEmailOUsername(request.login)
            ?: return ResponseEntity
                .status(HttpStatus.UNAUTHORIZED)
                .body(mapOf("error" to "Usuario no encontrado"))


        if (!passwordEncoder.matches(request.contrasena, usuario.contrasena)) {
            return ResponseEntity
                .status(HttpStatus.UNAUTHORIZED)
                .body(mapOf("error" to "Contraseña incorrecta"))
        }


        val rol = rolService.obtenerRolPorId(usuario.tipo_rol_id)
            ?: return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(mapOf("error" to "Rol no encontrado"))


        val token = jwtUtil.generarToken(usuario.email, rol.nombre)

        return ResponseEntity.ok(mapOf(
            "token"          to token,
            "email"          to usuario.email,
            "nombre_usuario" to usuario.nombre_usuario,
            "nombres"        to usuario.nombres,
            "apellidos"      to usuario.apellidos,
            "rol"            to rol.nombre
        ))
    }
    @GetMapping("/auth/me")
    fun me(@RequestHeader("Authorization") authHeader: String): ResponseEntity<*> {

        if (!authHeader.startsWith("Bearer ")) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(mapOf("error" to "Token no proporcionado"))
        }

        val token = authHeader.substring(7)


        val email = jwtUtil.validarToken(token)
        val rolNombre = jwtUtil.getRol(token)


        val usuario = usuarioService.buscarPorEmailOUsername(email)
            ?: return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(mapOf("error" to "Usuario no encontrado"))

        // 4. Responder con los datos del usuario
        return ResponseEntity.ok(mapOf(
            "id"               to usuario.id,
            "nombre_usuario"   to usuario.nombre_usuario,
            "nombres"          to usuario.nombres,
            "apellidos"        to usuario.apellidos,
            "email"            to usuario.email,
            "celular"          to usuario.celular,
            "direccion"        to usuario.direccion,
            "ciudad"           to usuario.ciudad,
            "rol"              to rolNombre
        ))
    }
}