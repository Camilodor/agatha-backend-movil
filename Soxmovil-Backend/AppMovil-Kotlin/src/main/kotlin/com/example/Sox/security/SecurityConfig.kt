package com.example.Sox.security



import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.HttpMethod
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.web.SecurityFilterChain
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter
import org.springframework.security.authentication.AuthenticationManager
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration


@Configuration
class SecurityConfig {

    @Bean
    fun securityFilterChain(http: HttpSecurity, jwtUtil: JwtUtil): SecurityFilterChain {
        http
            .csrf { it.disable() }
            .authorizeHttpRequests {
                // Público
                it.requestMatchers("/auth/**").permitAll()

                // Solo Administrador
                it.requestMatchers("/usuarios/**").hasRole("Administrador")
                it.requestMatchers("/roles/**").hasRole("Administrador")

                // Administrador y Bodeguero
                it.requestMatchers(HttpMethod.GET, "/productos/**").hasAnyRole("Administrador", "Bodeguero")
                it.requestMatchers("/productos/**").hasRole("Administrador")

                // Administrador y Conductor
                it.requestMatchers(HttpMethod.GET, "/despachos/**").hasAnyRole("Administrador", "Conductor")

                // Cualquier usuario autenticado
                it.anyRequest().authenticated()
            }
            .addFilterBefore(JwtFilter(jwtUtil), UsernamePasswordAuthenticationFilter::class.java)
            .httpBasic { it.disable() }
            .formLogin { it.disable() }

        return http.build()
    }

    @Bean
    fun authenticationManager(config: AuthenticationConfiguration): AuthenticationManager =
        config.authenticationManager
}
