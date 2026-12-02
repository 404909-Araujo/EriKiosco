package org.example.erikiosco.controller;

import lombok.RequiredArgsConstructor;
import org.example.erikiosco.services.DiagnosticoService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Descarga de un ZIP con lo necesario para revisar un problema (solo ADMIN).
 * Pensado para que el cliente lo mande por WhatsApp o mail, sin dar acceso a la máquina.
 */
@RestController
@RequiredArgsConstructor
public class DiagnosticoController {

    private static final DateTimeFormatter SELLO = DateTimeFormatter.ofPattern("yyyyMMdd-HHmm");

    private final DiagnosticoService diagnostico;

    @GetMapping("/diagnostico")
    public ResponseEntity<byte[]> descargar() {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"erikiosco-diagnostico-" + LocalDateTime.now().format(SELLO) + ".zip\"")
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(diagnostico.generar());
    }
}
