package org.example.erikiosco.controller;

import org.example.erikiosco.DTO.ProveedoresDto;
import org.example.erikiosco.DTO.UsuariosDto;
import org.example.erikiosco.services.ProveedoresServices;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/proveedores")
public class ProveedoresController {

    @Autowired
    private ProveedoresServices proveedoresServices;

    @PostMapping("/registrar")
    public ResponseEntity<ProveedoresDto> create(@RequestBody ProveedoresDto proveedoresDto) {
        ProveedoresDto creado = proveedoresServices.create(proveedoresDto);
        return ResponseEntity.status(HttpStatus.CREATED).body(creado);
    }

    @GetMapping("/listar")
    public ResponseEntity<List<ProveedoresDto>> findAll() {
        List<ProveedoresDto> proveedores = proveedoresServices.findAll();
        if(proveedores.isEmpty()) return ResponseEntity.noContent().build();
        return ResponseEntity.ok(proveedores);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProveedoresDto> findById(@PathVariable Long id) {
        Optional<ProveedoresDto> p = proveedoresServices.findById(id);
        return p.map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PutMapping("/actualizar/{id}")
    public ResponseEntity<ProveedoresDto> actualizar(@PathVariable Long id, @RequestBody ProveedoresDto proveedoresDto) {
        ProveedoresDto p = proveedoresServices.update(id, proveedoresDto);
        if(p == null) return ResponseEntity.notFound().build();
        return ResponseEntity.ok(p);
    }

    @PutMapping("/activar/{id}")
    public ResponseEntity<Void> activar(@PathVariable Long id) {
        Boolean act = proveedoresServices.activarProveedor(id);
        if(!act) return ResponseEntity.notFound().build();
        return ResponseEntity.ok().build();
    }

    @PutMapping("/desactivar/{id}")
    public ResponseEntity<Void> desactivar(@PathVariable Long id) {
        Boolean act = proveedoresServices.desactivarProveedor(id);
        if(!act) return ResponseEntity.notFound().build();
        return ResponseEntity.ok().build();
    }
}
