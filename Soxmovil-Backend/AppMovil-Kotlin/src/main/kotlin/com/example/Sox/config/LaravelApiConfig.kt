package com.example.Sox.config

import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.web.client.RestTemplate

@Configuration
class LaravelApiConfig {

    @Bean
    fun restTemplate(): RestTemplate {
        return RestTemplate()
    }
}