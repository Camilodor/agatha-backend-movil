package com.example.Sox.qr

import org.springframework.beans.factory.annotation.Autowired
import org.springframework.beans.factory.annotation.Value
import org.springframework.http.*
import org.springframework.stereotype.Service
import org.springframework.web.client.RestTemplate

@Service
class ServiceLaravelQr {

    @Autowired
    lateinit var restTemplate: RestTemplate

    @Value("\${app.laravel-url}")
    lateinit var laravelUrl: String

    @Value("\${app.laravel-token}")
    lateinit var token: String

    fun obtenerQrData(id: Int): String {

        val url = "$laravelUrl/api/despachos/$id/qr-data"

        val headers = HttpHeaders()
        headers.set("Authorization", token)

        val entity = HttpEntity<String>(headers)

        val response = restTemplate.exchange(
            url,
            HttpMethod.GET,
            entity,
            String::class.java
        )

        return response.body ?: "{}"
    }
}