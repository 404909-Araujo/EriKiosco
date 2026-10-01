package org.example.erikiosco.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.erikiosco.DTO.CompraRequestDto;
import org.example.erikiosco.DTO.ComprasDto;
import org.example.erikiosco.services.ComprasService;
import org.springframework.format.annotation.DateTimeFormat;
import org.example.erikiosco.security.UsuarioActual;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/compras")
@RequiredArgsConstructor
public class ComprasController {

    private final ComprasService comprasService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ComprasDto registrar(@Valid @RequestBody CompraRequestDto compra, @AuthenticationPrincipal Jwt jwt) {
        return comprasService.create(compra, UsuarioActual.id(jwt));
    }

    /** Compras activas. Con ?fecha=2026-09-30 devuelve solo las de ese día. */
    @GetMapping
    public List<ComprasDto> listar(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) {
        return fecha == null ? comprasService.findAll() : comprasService.findByFecha(fecha);
    }

    @GetMapping("/{id}")
    public ComprasDto obtener(@PathVariable Long id) {
        return comprasService.findById(id);
    }

    @PatchMapping("/{id}/anular")
    public ComprasDto anular(@PathVariable Long id) {
        return comprasService.anular(id);
    }
}
