package org.example.erikiosco.services.impl;

import org.example.erikiosco.services.AuditoriaService;
import org.junit.jupiter.api.Test;
import org.springframework.core.env.Environment;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipInputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class DiagnosticoServiceImplTest {

    private final JdbcTemplate jdbc = mock(JdbcTemplate.class);
    private final Environment entorno = mock(Environment.class);
    private final AuditoriaService auditoria = mock(AuditoriaService.class);

    @Test
    void armaUnZipConElResumenYElLog() throws Exception {
        when(jdbc.execute(any(ConnectionCallback.class)))
                .thenAnswer(inv -> ((ConnectionCallback<?>) inv.getArgument(0)).doInConnection(conexionFalsa("PostgreSQL", "jdbc:postgresql://host:5432/base?password=secreto")));
        when(jdbc.queryForObject(anyString(), eq(Long.class))).thenReturn(3L);
        when(jdbc.query(anyString(), any(org.springframework.jdbc.core.RowMapper.class))).thenReturn(List.of());
        when(entorno.getActiveProfiles()).thenReturn(new String[]{"prod"});
        when(entorno.getProperty("server.port", "8080")).thenReturn("8080");

        DiagnosticoServiceImpl servicio = new DiagnosticoServiceImpl(jdbc, auditoria, entorno);
        ReflectionTestUtils.setField(servicio, "archivoDeLog", "");

        Map<String, String> archivos = descomprimir(servicio.generar());

        assertTrue(archivos.containsKey("resumen.txt"));
        assertTrue(archivos.containsKey("ultimas-lineas-del-log.txt"));
        String resumen = archivos.get("resumen.txt");
        assertTrue(resumen.contains("PostgreSQL"), resumen);
        assertTrue(resumen.contains("usuarios:"), resumen);
        assertTrue(resumen.contains("prod"), resumen);
    }

    @Test
    void elResumenNoMuestraContrasenas() {
        assertEquals("jdbc:postgresql://host/base?password=***", DiagnosticoServiceImpl.enmascarar("jdbc:postgresql://host/base?password=abc123"));
        assertEquals("apikey=***", DiagnosticoServiceImpl.enmascarar("apikey=123456"));
        assertEquals("todo normal", DiagnosticoServiceImpl.enmascarar("todo normal"));
    }

    @Test
    void sinArchivoDeLog_loAvisaEnElZip() throws Exception {
        when(jdbc.execute(any(ConnectionCallback.class)))
                .thenAnswer(inv -> ((ConnectionCallback<?>) inv.getArgument(0)).doInConnection(conexionFalsa("Microsoft SQL Server", "jdbc:sqlserver://x")));
        when(jdbc.queryForObject(anyString(), eq(Long.class))).thenReturn(0L);
        when(jdbc.query(anyString(), any(org.springframework.jdbc.core.RowMapper.class))).thenReturn(List.of());
        when(entorno.getActiveProfiles()).thenReturn(new String[0]);

        DiagnosticoServiceImpl servicio = new DiagnosticoServiceImpl(jdbc, auditoria, entorno);
        ReflectionTestUtils.setField(servicio, "archivoDeLog", "logs/que-no-existe.log");

        Map<String, String> archivos = descomprimir(servicio.generar());

        assertTrue(archivos.get("ultimas-lineas-del-log.txt").contains("Todavía no hay archivo de log"));
    }

    private static java.sql.Connection conexionFalsa(String producto, String url) {
        java.sql.Connection c = mock(java.sql.Connection.class);
        java.sql.DatabaseMetaData m = mock(java.sql.DatabaseMetaData.class);
        try {
            when(c.getMetaData()).thenReturn(m);
            when(m.getDatabaseProductName()).thenReturn(producto);
            when(m.getDatabaseProductVersion()).thenReturn("16.2");
            when(m.getURL()).thenReturn(url);
        } catch (java.sql.SQLException e) {
            throw new IllegalStateException(e);
        }
        return c;
    }

    private static Map<String, String> descomprimir(byte[] zip) throws Exception {
        Map<String, String> archivos = new LinkedHashMap<>();
        try (ZipInputStream in = new ZipInputStream(new ByteArrayInputStream(zip), StandardCharsets.UTF_8)) {
            java.util.zip.ZipEntry e;
            while ((e = in.getNextEntry()) != null) {
                archivos.put(e.getName(), new String(in.readAllBytes(), StandardCharsets.UTF_8));
            }
        }
        return archivos;
    }
}
