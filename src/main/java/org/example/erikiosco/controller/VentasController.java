package org.example.erikiosco.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.erikiosco.DTO.VentaRequestDto;
import org.example.erikiosco.DTO.VentasDto;
import org.example.erikiosco.services.VentasService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/ventas")
@RequiredArgsConstructor
public class VentasController {

    private final VentasService ventasService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public VentasDto registrar(@Valid @RequestBody VentaRequestDto venta) {
        return ventasService.create(venta);
    }

    /** Ventas activas. Con ?fecha=2026-09-30 devuelve solo las de ese día. */
    @GetMapping
    public List<VentasDto> listar(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) {
        return fecha == null ? ventasService.findAll() : ventasService.findByFecha(fecha);
    }

    @GetMapping("/{id}")
    public VentasDto obtener(@PathVariable Long id) {
        return ventasService.findById(id);
    }

    @PatchMapping("/{id}/anular")
    public VentasDto anular(@PathVariable Long id) {
        return ventasService.anular(id);
    }
}
