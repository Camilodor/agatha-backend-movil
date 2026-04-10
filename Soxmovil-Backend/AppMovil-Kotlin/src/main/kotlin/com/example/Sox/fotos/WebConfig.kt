package com.example.Sox.config

import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Configuration
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer

/**
 * Mapea la carpeta "uploads/" como recurso estático accesible en /storage/
 *
 * Así las fotos guardadas en:
 *   uploads/fotos/entregas/archivo.jpg
 *
 * Son accesibles en:
 *   http://host:8080/storage/fotos/entregas/archivo.jpg
 *
 * Igual que Laravel con storage:link
 */
@Configuration
class WebConfig : WebMvcConfigurer {

    @Value("\${app.upload-dir:uploads}")
    lateinit var uploadDir: String

    override fun addResourceHandlers(registry: ResourceHandlerRegistry) {
        registry
            .addResourceHandler("/storage/**")
            .addResourceLocations("file:$uploadDir/")
    }
}