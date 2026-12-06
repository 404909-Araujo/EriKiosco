package org.example.erikiosco.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.erikiosco.DTO.AjusteStockDto;
import org.example.erikiosco.DTO.AjusteStockRequestDto;
import org.example.erikiosco.security.UsuarioActual;
import org.example.erikiosco.services.AjustesStockService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

/** Bajas de stock sin venta (consumo propio, rotura, vencimiento). Solo ADMIN. */
@RestController
@RequestMapping("/ajustes-stock")
@RequiredArgsConstructor
public class AjustesStockController {

    private final AjustesStockService ajustesStockService;

    /** Con ?fecha=2026-09-30 devuelve los ajustes de ese día; sin fecha, los de hoy. */
    @GetMapping
    public List<AjusteStockDto> listar(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) {
        return ajustesStockService.listar(fecha == null ? LocalDate.now() : fecha);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AjusteStockDto crear(@Valid @RequestBody AjusteStockRequestDto ajuste, @AuthenticationPrincipal Jwt jwt) {
        return ajustesStockService.crear(ajuste, UsuarioActual.id(jwt));
    }

    @PatchMapping("/{id}/anular")
    public AjusteStockDto anular(@PathVariable Long id) {
        return ajustesStockService.anular(id);
    }
}
