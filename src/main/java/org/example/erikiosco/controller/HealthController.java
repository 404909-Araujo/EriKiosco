package org.example.erikiosco.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Para saber si el servidor está levantado. ("/" queda para la aplicación web.) */
@RestController
public class HealthController {
    @GetMapping("/estado")
    public String home() {
        return "✅ Servidor EriKiosco en línea y funcionando!";
    }
}
