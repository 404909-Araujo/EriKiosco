package org.example.erikiosco.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.erikiosco.DTO.ProductosDto;
import org.example.erikiosco.services.ProductosService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/productos")
@RequiredArgsConstructor
public class ProductosController {

    private final ProductosService productosService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProductosDto crear(@Valid @RequestBody ProductosDto productoDto) {
        return productosService.create(productoDto);
    }

    @GetMapping
    public List<ProductosDto> listar() {
        return productosService.findAll();
    }

    @GetMapping("/stock-bajo")
    public List<ProductosDto> stockBajo() {
        return productosService.findConStockBajo();
    }

    @GetMapping("/{id}")
    public ProductosDto obtener(@PathVariable Long id) {
        return productosService.findById(id);
    }

    @PutMapping("/{id}")
    public ProductosDto actualizar(@PathVariable Long id, @Valid @RequestBody ProductosDto productoDto) {
        return productosService.update(id, productoDto);
    }

    @PatchMapping("/{id}/activar")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void activar(@PathVariable Long id) {
        productosService.activar(id);
    }

    @PatchMapping("/{id}/desactivar")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void desactivar(@PathVariable Long id) {
        productosService.desactivar(id);
    }
}
