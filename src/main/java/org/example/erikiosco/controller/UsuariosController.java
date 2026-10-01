package org.example.erikiosco.controller;

import org.example.erikiosco.DTO.UsuarioLoginDto;
import org.example.erikiosco.DTO.UsuarioLoginResponseDto;
import org.example.erikiosco.DTO.UsuarioRegistroDto;
import org.example.erikiosco.DTO.UsuariosDto;
import org.example.erikiosco.services.UsuariosService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/usuarios")
public class UsuariosController {
    @Autowired
    private UsuariosService usuariosService;

    @PostMapping("/registrar")
    public ResponseEntity<UsuariosDto> registrar(@RequestBody UsuarioRegistroDto usuariosDto) {
        UsuariosDto creado = usuariosService.create(usuariosDto);
        return ResponseEntity.status(HttpStatus.CREATED).body(creado);
    }

    @PostMapping("/login")
    public ResponseEntity<UsuarioLoginResponseDto> login(@RequestBody UsuarioLoginDto usuariosDto) {
        UsuarioLoginResponseDto creado = usuariosService.login(usuariosDto);
        if(creado.getMensaje().equalsIgnoreCase("Login Exitoso")){
            return ResponseEntity.status(HttpStatus.OK).body(creado);
        }
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(creado);
    }

    @GetMapping("/listar")
    public ResponseEntity<List<UsuariosDto>> listar() {
        List<UsuariosDto> user = usuariosService.findAll();
        if(user.isEmpty()){
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.ok(user);
    }
    @GetMapping("/{id}")
    public ResponseEntity<UsuariosDto> obtenerPorId(@PathVariable Long id) {
        Optional<UsuariosDto> user = usuariosService.findById(id);
        return user.map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND).build());
    }

    @PutMapping("/actualizar/{id}")
    public ResponseEntity<UsuariosDto> actualizar(@PathVariable Long id,@RequestBody UsuariosDto usuariosDto) {
        UsuariosDto actualizado = usuariosService.update(id, usuariosDto);
        if(actualizado==null){
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(actualizado);
    }

    @PutMapping("/desactivar/{id}")
    public ResponseEntity<Void> desactivar(@PathVariable Long id) {
        Boolean deasactivado = usuariosService.desactivarUsuario(id);
        if (!deasactivado) {
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.ok().build();
    }

    @PutMapping("/activar/{id}")
    public ResponseEntity<Void> activar(@PathVariable Long id) {
        Boolean activado = usuariosService.activarUsuario(id);
        if (!activado) {
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.ok().build();
    }
}
