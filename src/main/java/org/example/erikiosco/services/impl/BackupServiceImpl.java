package org.example.erikiosco.services.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.erikiosco.DTO.BackupDto;
import org.example.erikiosco.exception.BusinessException;
import org.example.erikiosco.services.AuditoriaService;
import org.example.erikiosco.services.BackupService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Backups de la base con BACKUP DATABASE, por la misma conexión del sistema (no hace falta otro programa
 * ni escribir la contraseña en ningún lado). El archivo .bak lo escribe el servicio de SQL Server en su
 * carpeta de backups (o en erikiosco.backup.carpeta). Se hace uno automático todos los días.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BackupServiceImpl implements BackupService {

    private static final Pattern NOMBRE_VALIDO = Pattern.compile("[A-Za-z0-9_]+");
    private static final DateTimeFormatter SELLO = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");

    private final JdbcTemplate jdbc;
    private final AuditoriaService auditoria;

    @Value("${erikiosco.backup.automatico:true}")
    private boolean automatico;

    /** Carpeta donde escribe SQL Server (vacía = su carpeta de backups por defecto). */
    @Value("${erikiosco.backup.carpeta:}")
    private String carpeta;

    private Boolean esSqlServer;

    /** Solo con SQL Server: en PostgreSQL (la nube) los backups los hace el proveedor de la base. */
    @Override
    public boolean disponible() {
        if (esSqlServer == null) {
            esSqlServer = Boolean.TRUE.equals(jdbc.execute((java.sql.Connection c) ->
                    c.getMetaData().getDatabaseProductName().toLowerCase().contains("sql server")));
        }
        return esSqlServer;
    }

    /** Todos los días (por defecto a las 23:30), mientras el sistema esté abierto. */
    @Scheduled(cron = "${erikiosco.backup.cron:0 30 23 * * *}")
    public void backupDiario() {
        if (!automatico || !disponible()) return;
        try {
            BackupDto b = hacer("automático");
            log.info("Backup automático listo: {}", b.archivo());
        } catch (RuntimeException e) {
            log.error("Falló el backup automático", e);
        }
    }

    @Override
    public BackupDto hacer(String motivo) {
        if (!disponible()) {
            throw new BusinessException("Con esta base los backups los hace automáticamente el proveedor");
        }
        String base = jdbc.queryForObject("SELECT DB_NAME()", String.class);
        if (base == null || !NOMBRE_VALIDO.matcher(base).matches()) {
            throw new BusinessException("Nombre de base inesperado: " + base);
        }
        String archivo = base + "_" + LocalDateTime.now().format(SELLO) + ".bak";
        if (!carpeta.isBlank()) {
            String c = carpeta.trim();
            archivo = c + (c.endsWith("\\") || c.endsWith("/") ? "" : "\\") + archivo;
        }
        try {
            // BACKUP no acepta parámetros para el destino; el nombre de la base ya se validó y el de archivo lo arma el sistema
            jdbc.execute("BACKUP DATABASE [" + base + "] TO DISK = N'" + archivo.replace("'", "''")
                    + "' WITH INIT, CHECKSUM, NAME = N'EriKiosco (" + motivo.replace("'", "") + ")'");
        } catch (DataAccessException e) {
            throw new BusinessException("SQL Server no pudo hacer el backup: " + e.getMostSpecificCause().getMessage());
        }
        List<BackupDto> ultimos = recientes();
        BackupDto hecho = ultimos.isEmpty() ? new BackupDto(LocalDateTime.now(), archivo, 0, motivo) : ultimos.get(0);
        if (!"automático".equals(motivo)) {
            auditoria.registrar("BACKUP", "Base", null, "Backup manual en " + hecho.archivo());
        }
        return hecho;
    }

    @Override
    public List<BackupDto> recientes() {
        if (!disponible()) {
            return List.of();
        }
        return jdbc.query("""
                SELECT TOP 10 s.backup_finish_date, m.physical_device_name, s.backup_size, s.name
                FROM msdb.dbo.backupset s
                JOIN msdb.dbo.backupmediafamily m ON m.media_set_id = s.media_set_id
                WHERE s.database_name = DB_NAME() AND s.type = 'D'
                ORDER BY s.backup_finish_date DESC""",
                (rs, i) -> new BackupDto(rs.getTimestamp(1).toLocalDateTime(), rs.getString(2), rs.getLong(3), rs.getString(4)));
    }
}
