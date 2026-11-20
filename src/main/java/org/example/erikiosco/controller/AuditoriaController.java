package org.example.erikiosco.controller;

import lombok.RequiredArgsConstructor;
import org.example.erikiosco.DTO.AuditoriaDto;
import org.example.erikiosco.services.AuditoriaService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/** Registro de acciones sensibles (solo ADMIN). */
@RestController
@RequestMapping("/auditoria")
@RequiredArgsConstructor
public class AuditoriaController {

    private final AuditoriaService auditoriaService;

    /** Ej: /auditoria?desde=2026-11-01&hasta=2026-11-30 (sin fechas: los últimos 30 días). */
    @GetMapping
    public List<AuditoriaDto> buscar(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        LocalDate fin = hasta == null ? LocalDate.now() : hasta;
        return auditoriaService.buscar(desde == null ? fin.minusDays(30) : desde, fin);
    }
}
