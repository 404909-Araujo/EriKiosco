package org.example.erikiosco.controller;

import org.springframework.web.bind.annotation.GetMapping;

public class HealthController {
    @GetMapping("/")
    public String home() {
        return "✅ Servidor EriKiosco en línea y funcionando!";
    }
}
