package org.example.erikiosco.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.erikiosco.DTO.UsuarioLoginDto;
import org.example.erikiosco.DTO.UsuarioLoginResponseDto;
import org.example.erikiosco.DTO.UsuarioRegistroDto;
import org.example.erikiosco.DTO.UsuariosDto;
import org.example.erikiosco.services.UsuariosService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/usuarios")
@RequiredArgsConstructor
public class UsuariosController {

    private final UsuariosService usuariosService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UsuariosDto registrar(@Valid @RequestBody UsuarioRegistroDto usuariosDto) {
        return usuariosService.create(usuariosDto);
    }

    /** 200 con los datos del usuario, o 401 si las credenciales no son válidas. */
    @PostMapping("/login")
    public UsuarioLoginResponseDto login(@Valid @RequestBody UsuarioLoginDto usuariosDto) {
        return usuariosService.login(usuariosDto);
    }

    @GetMapping
    public List<UsuariosDto> listar() {
        return usuariosService.findAll();
    }

    @GetMapping("/{id}")
    public UsuariosDto obtenerPorId(@PathVariable Long id) {
        return usuariosService.findById(id);
    }

    @PutMapping("/{id}")
    public UsuariosDto actualizar(@PathVariable Long id, @Valid @RequestBody UsuariosDto usuariosDto) {
        return usuariosService.update(id, usuariosDto);
    }

    @PatchMapping("/{id}/desactivar")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void desactivar(@PathVariable Long id) {
        usuariosService.desactivarUsuario(id);
    }

    @PatchMapping("/{id}/activar")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void activar(@PathVariable Long id) {
        usuariosService.activarUsuario(id);
    }
}
