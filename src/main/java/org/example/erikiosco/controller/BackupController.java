package org.example.erikiosco.controller;

import lombok.RequiredArgsConstructor;
import org.example.erikiosco.DTO.BackupDto;
import org.example.erikiosco.services.BackupService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Copias de seguridad de la base (solo ADMIN). */
@RestController
@RequestMapping("/backups")
@RequiredArgsConstructor
public class BackupController {

    private final BackupService backupService;

    /** false cuando los backups los hace el proveedor de la base (PostgreSQL en la nube). */
    @GetMapping("/disponible")
    public boolean disponible() {
        return backupService.disponible();
    }

    @GetMapping
    public List<BackupDto> recientes() {
        return backupService.recientes();
    }

    /** Hace un backup ahora. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BackupDto hacer() {
        return backupService.hacer("manual");
    }
}
