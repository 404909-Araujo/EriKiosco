package org.example.erikiosco.controller;

import org.example.erikiosco.DTO.ProductosDto;
import org.example.erikiosco.repository.ProductosRepository;
import org.example.erikiosco.services.ProductosService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/productos")
public class ProductosController {

    @Autowired
    private ProductosService productosService;


    @PostMapping("/registrar")
    public ResponseEntity<String> crearProducto(@RequestBody ProductosDto productoDto) {
        productosService.create(productoDto);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body("✅ Producto creado correctamente");
    }

    @GetMapping("/listar")
    public ResponseEntity<List<ProductosDto>> findAll() {
        List<ProductosDto> productos = productosService.findAll();
        if (productos.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
        }
        return ResponseEntity.ok(productos);
    }
}
