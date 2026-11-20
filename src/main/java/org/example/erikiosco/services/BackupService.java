package org.example.erikiosco.services;

import org.example.erikiosco.DTO.BackupDto;

import java.util.List;

public interface BackupService {
    /** Si el sistema puede hacer los backups (con SQL Server sí; en la nube los hace el proveedor). */
    boolean disponible();

    /** Hace un backup completo de la base ahora (BACKUP DATABASE) y lo devuelve. */
    BackupDto hacer(String motivo);

    /** Los últimos backups de esta base que registró SQL Server. */
    List<BackupDto> recientes();
}
