package org.example.erikiosco.controller;

import org.example.erikiosco.util.VersionApp;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;

/** Para saber si el servidor está levantado. ("/" queda para la aplicación web.) */
@RestController
public class HealthController {

    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @GetMapping("/estado")
    public String home() {
        return "✅ Servidor EriKiosco en línea y funcionando!";
    }

    /** Versión que está corriendo (la muestra la app y sirve para soporte). */
    @GetMapping("/estado/version")
    public Map<String, String> version() {
        Map<String, String> datos = new LinkedHashMap<>();
        datos.put("version", VersionApp.version());
        datos.put("horaDelServidor", LocalDateTime.now().format(HORA));
        return datos;
    }
}
