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

    /** Ej: /productos?buscar=coca&soloActivos=true */
    @GetMapping
    public List<ProductosDto> listar(@RequestParam(required = false) String buscar,
                                     @RequestParam(defaultValue = "false") boolean soloActivos) {
        return productosService.buscar(buscar, soloActivos);
    }

    /** Para el lector de código de barras. */
    @GetMapping("/codigo/{codigo}")
    public ProductosDto porCodigo(@PathVariable String codigo) {
        return productosService.findByCodigoBarras(codigo);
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
