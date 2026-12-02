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
    private final org.example.erikiosco.services.ExportacionService exportacion;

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

    /**
     * Descarga un ZIP con un CSV por tabla, para que el dueño tenga su propia copia y se la pueda pasar
     * al contador. Funciona igual en SQL Server y en PostgreSQL.
     */
    @GetMapping("/exportar")
    public org.springframework.http.ResponseEntity<byte[]> exportar() {
        return org.springframework.http.ResponseEntity.ok()
                .header(org.springframework.http.HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"erikiosco-respaldo-"
                                + java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd-HHmm"))
                                + ".zip\"")
                .contentType(org.springframework.http.MediaType.APPLICATION_OCTET_STREAM)
                .body(exportacion.respaldoCsv());
    }
}
