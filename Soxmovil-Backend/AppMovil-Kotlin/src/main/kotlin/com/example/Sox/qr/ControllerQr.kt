package com.example.Sox.qr

import org.springframework.beans.factory.annotation.Autowired
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/qr")
class ControllerQr {

    @Autowired
    lateinit var serviceLaravelQr: ServiceLaravelQr

    @GetMapping("/planilla/{id}")
    fun obtenerQr(@PathVariable id: Int): String {
        return serviceLaravelQr.obtenerQrData(id)
    }
}