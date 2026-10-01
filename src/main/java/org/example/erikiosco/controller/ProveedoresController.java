package org.example.erikiosco.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.erikiosco.DTO.ProveedoresDto;
import org.example.erikiosco.services.ProveedoresServices;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/proveedores")
@RequiredArgsConstructor
public class ProveedoresController {

    private final ProveedoresServices proveedoresServices;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProveedoresDto crear(@Valid @RequestBody ProveedoresDto proveedoresDto) {
        return proveedoresServices.create(proveedoresDto);
    }

    @GetMapping
    public List<ProveedoresDto> listar() {
        return proveedoresServices.findAll();
    }

    @GetMapping("/{id}")
    public ProveedoresDto obtener(@PathVariable Long id) {
        return proveedoresServices.findById(id);
    }

    @PutMapping("/{id}")
    public ProveedoresDto actualizar(@PathVariable Long id, @Valid @RequestBody ProveedoresDto proveedoresDto) {
        return proveedoresServices.update(id, proveedoresDto);
    }

    @PatchMapping("/{id}/activar")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void activar(@PathVariable Long id) {
        proveedoresServices.activarProveedor(id);
    }

    @PatchMapping("/{id}/desactivar")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void desactivar(@PathVariable Long id) {
        proveedoresServices.desactivarProveedor(id);
    }
}
