package org.example.erikiosco.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.erikiosco.entity.Rol;
import org.example.erikiosco.entity.UsuariosEntity;
import org.example.erikiosco.repository.UsuariosRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * En una base vacía nadie podría loguearse ni crear usuarios (eso lo hace un ADMIN).
 * Si no hay ningún usuario y están definidos ADMIN_NOMBRE y ADMIN_CONTRASENA, se crea ese ADMIN.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AdminInicial implements ApplicationRunner {

    private final UsuariosRepository usuariosRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${erikiosco.admin-inicial.nombre:}")
    private String nombre;

    @Value("${erikiosco.admin-inicial.contrasena:}")
    private String contrasena;

    @Override
    public void run(ApplicationArguments args) {
        if (usuariosRepository.count() > 0) {
            return;
        }
        if (nombre.isBlank() || contrasena.isBlank()) {
            log.info("No hay usuarios en la base: el primer ADMIN se puede crear desde la pantalla de inicio de sesión.");
            return;
        }
        UsuariosEntity admin = new UsuariosEntity();
        admin.setNombre(nombre.trim());
        admin.setRol(Rol.ADMIN);
        admin.setContrasena(passwordEncoder.encode(contrasena));
        admin.setActivo(true);
        usuariosRepository.save(admin);
        log.info("Se creó el usuario ADMIN inicial '{}'", admin.getNombre());
    }
}
