package org.example.erikiosco.services.impl;

import org.example.erikiosco.services.AuditoriaService;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ExportacionServiceImplTest {

    private final JdbcTemplate jdbc = mock(JdbcTemplate.class);
    private final AuditoriaService auditoria = mock(AuditoriaService.class);

    @Test
    void respaldo_traeUnCsvPorTablaYElInstructivo() throws IOException {
        Map<String, Object> fila = new LinkedHashMap<>();
        fila.put("id_usuario", 1L);
        fila.put("nombre", "Lorenzo");
        fila.put("rol", "ADMIN");
        fila.put("activo", true);

        when(jdbc.queryForList(anyString())).thenReturn(List.of(fila));

        Map<String, String> archivos = descomprimir(new ExportacionServiceImpl(jdbc, auditoria).respaldoCsv());

        assertTrue(archivos.containsKey("Usuarios.csv"));
        assertTrue(archivos.containsKey("Ventas.csv"));
        assertTrue(archivos.containsKey("LEEME.txt"));

        String usuarios = archivos.get("Usuarios.csv");
        assertTrue(usuarios.startsWith("id_usuario;nombre;rol;activo\n"), usuarios);
        assertTrue(usuarios.contains("Lorenzo;ADMIN;si"), usuarios);
    }

    @Test
    void laConsultaDeUsuariosNoPideLosHasheesDeContrasena() {
        when(jdbc.queryForList(anyString())).thenReturn(List.of());

        new ExportacionServiceImpl(jdbc, auditoria).respaldoCsv();

        org.mockito.Mockito.verify(jdbc).queryForList(eq("SELECT id_usuario, nombre, rol, activo FROM Usuarios"));
    }

    @Test
    void celda_escapaComillasYPuntoYComaYUsaComaDecimal() {
        assertEquals("2,50", ExportacionServiceImpl.celda(new BigDecimal("2.50")));
        assertEquals("Gaseosa 1.5 l", ExportacionServiceImpl.celda("Gaseosa 1.5 l"));
        assertEquals("\"a;b\"", ExportacionServiceImpl.celda("a;b"));
        assertEquals("\"dijo \"\"hola\"\"\"", ExportacionServiceImpl.celda("dijo \"hola\""));
        assertEquals("", ExportacionServiceImpl.celda(null));
    }

    @Test
    void tablaVacia_noRompe() throws IOException {
        when(jdbc.queryForList(anyString())).thenReturn(List.of());

        Map<String, String> archivos = descomprimir(new ExportacionServiceImpl(jdbc, auditoria).respaldoCsv());

        assertTrue(archivos.get("Ventas.csv").contains("sin datos"));
    }

    private static Map<String, String> descomprimir(byte[] zip) throws IOException {
        Map<String, String> archivos = new LinkedHashMap<>();
        try (ZipInputStream in = new ZipInputStream(new ByteArrayInputStream(zip), StandardCharsets.UTF_8)) {
            ZipEntry e;
            while ((e = in.getNextEntry()) != null) {
                archivos.put(e.getName(), new String(in.readAllBytes(), StandardCharsets.UTF_8));
            }
        }
        assertFalse(archivos.isEmpty());
        return archivos;
    }
}
