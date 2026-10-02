package org.example.erikiosco.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.erikiosco.DTO.PromocionDto;
import org.example.erikiosco.DTO.PromocionRequestDto;
import org.example.erikiosco.services.PromocionesService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Consultar: cualquier usuario logueado. Crear, editar, activar y desactivar: solo ADMIN. */
@RestController
@RequestMapping("/promociones")
@RequiredArgsConstructor
public class PromocionesController {

    private final PromocionesService promocionesService;

    /** Ej: /promociones?soloVigentes=true (las que se pueden vender hoy) */
    @GetMapping
    public List<PromocionDto> listar(@RequestParam(defaultValue = "false") boolean soloVigentes) {
        return promocionesService.listar(soloVigentes);
    }

    @GetMapping("/{id}")
    public PromocionDto obtener(@PathVariable Long id) {
        return promocionesService.findById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PromocionDto crear(@Valid @RequestBody PromocionRequestDto dto) {
        return promocionesService.create(dto);
    }

    @PutMapping("/{id}")
    public PromocionDto actualizar(@PathVariable Long id, @Valid @RequestBody PromocionRequestDto dto) {
        return promocionesService.update(id, dto);
    }

    @PatchMapping("/{id}/activar")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void activar(@PathVariable Long id) {
        promocionesService.activar(id);
    }

    @PatchMapping("/{id}/desactivar")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void desactivar(@PathVariable Long id) {
        promocionesService.desactivar(id);
    }
}
