package org.example.erikiosco.controller;

import org.example.erikiosco.DTO.ComprasDto;
import org.example.erikiosco.DTO.ProductosDto;
import org.example.erikiosco.services.ComprasService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/compras")
public class ComprasController {

    @Autowired
    private ComprasService comprasService;

    @PostMapping("/registrar")
    public ResponseEntity<ComprasDto> registrar(@RequestBody ComprasDto compra) {
        ComprasDto nuevaCompra = comprasService.create(compra);
        return ResponseEntity.status(HttpStatus.CREATED).body(nuevaCompra);
    }

    @GetMapping("/listar")
    public ResponseEntity<List<ComprasDto>> findAll() {
        List<ComprasDto> compras = comprasService.findAll();
        if (compras.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
        }
        return ResponseEntity.ok(compras);
    }
    @GetMapping("/listar/{id}")
    public ResponseEntity<ComprasDto> findById(@PathVariable Long id) {
        Optional<ComprasDto> compras = comprasService.findById(id);
        return compras.map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/listar/por-dia")
    public ResponseEntity<List<ComprasDto>> listarPorDia(@RequestParam("fecha") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDate fecha) {
        return ResponseEntity.ok(comprasService.findByFecha(fecha));
    }
    @PutMapping("/actualizar/{id}")
    public ResponseEntity<ComprasDto> actualizar(@PathVariable Long id, @RequestBody ComprasDto compra) {
        ComprasDto a = comprasService.update(id, compra);
        if (a == null) return ResponseEntity.notFound().build();
        return ResponseEntity.ok(a);
    }
    @PutMapping("/borrar/{id}")
    public ResponseEntity<Void> borrar(@PathVariable Long id) {
        boolean borrado = comprasService.delete(id);
        if (borrado) {
            return ResponseEntity.noContent().build(); // 204 No Content
        } else {
            return ResponseEntity.notFound().build();  // 404 Not Found
        }
    }

}
