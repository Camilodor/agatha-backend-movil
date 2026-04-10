package com.example.Sox.security

import io.jsonwebtoken.Jwts
import io.jsonwebtoken.SignatureAlgorithm
import io.jsonwebtoken.security.Keys
import org.springframework.stereotype.Component
import java.util.Date

@Component
class JwtUtil {

    private val secretKey = Keys.secretKeyFor(SignatureAlgorithm.HS256)

    fun generarToken(email: String, rol: String): String {
        return Jwts.builder()
            .setSubject(email)
            .claim("rol", rol)
            .setIssuedAt(Date())
            .setExpiration(Date(System.currentTimeMillis() + 1000 * 60 * 60))
            .signWith(secretKey)
            .compact()
    }

    fun validarToken(token: String): String = getClaims(token).subject

    fun getRol(token: String): String = getClaims(token)["rol"] as String

    private fun getClaims(token: String) = Jwts.parserBuilder()
        .setSigningKey(secretKey)
        .build()
        .parseClaimsJws(token)
        .body
}
