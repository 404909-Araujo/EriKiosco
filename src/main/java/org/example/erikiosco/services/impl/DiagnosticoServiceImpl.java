package org.example.erikiosco.services.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.erikiosco.exception.BusinessException;
import org.example.erikiosco.services.AuditoriaService;
import org.example.erikiosco.services.DiagnosticoService;
import org.example.erikiosco.util.VersionApp;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.TimeZone;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Junta en un ZIP lo que hace falta para diagnosticar: versión, datos de la base, cantidades de cada
 * tabla, configuración (sin contraseñas) y las últimas líneas del log.
 *
 * <p>La idea es que el cliente apriete un botón y te mande el archivo, sin dar acceso remoto a la máquina.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DiagnosticoServiceImpl implements DiagnosticoService {

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final Pattern SECRETO = Pattern.compile("(?i)(password|pwd|secret|apikey|clave)=[^;&\\s]*");
    private static final int LINEAS_DE_LOG = 500;

    private final JdbcTemplate jdbc;
    private final AuditoriaService auditoria;
    private final Environment entorno;

    @Value("${logging.file.name:}")
    private String archivoDeLog;

    @Override
    public byte[] generar() {
        ByteArrayOutputStream salida = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(salida, StandardCharsets.UTF_8)) {
            agregar(zip, "resumen.txt", resumen());
            agregar(zip, "ultimas-lineas-del-log.txt", ultimasLineasDeLog());
        } catch (IOException e) {
            log.error("No se pudo armar el diagnóstico", e);
            throw new BusinessException("No se pudo armar el diagnóstico: " + e.getMessage());
        }
        auditoria.registrar("DESCARGAR_DIAGNOSTICO", "Sistema", null, "Se descargó el diagnóstico del sistema");
        return salida.toByteArray();
    }

    private String resumen() {
        String producto = base("name");
        StringBuilder t = new StringBuilder();
        t.append("Diagnóstico de EriKiosco\n")
                .append("========================\n\n")
                .append("Versión:            ").append(VersionApp.version()).append('\n')
                .append("Generado:           ").append(LocalDateTime.now().format(FECHA)).append('\n')
                .append("Zona horaria:       ").append(TimeZone.getDefault().getID()).append('\n')
                .append("Java:               ").append(System.getProperty("java.version")).append('\n')
                .append("Sistema operativo:  ").append(System.getProperty("os.name")).append(' ')
                .append(System.getProperty("os.version")).append('\n')
                .append("Perfiles activos:   ").append(String.join(", ", entorno.getActiveProfiles())).append('\n')
                .append("Puerto:             ").append(entorno.getProperty("server.port", "8080")).append("\n\n");

        t.append("Base de datos\n-------------\n");
        t.append("Producto:           ").append(producto).append('\n');
        t.append("Versión:            ").append(base("version")).append('\n');
        t.append("URL:                ").append(enmascarar(urlDeLaBase())).append("\n\n");

        String activo = esSqlServer(producto) ? "activo = 1" : "activo = TRUE";
        t.append("Cantidades\n----------\n");
        for (String[] c : new String[][]{
                {"usuarios", "SELECT COUNT(*) FROM Usuarios"},
                {"usuarios activos", "SELECT COUNT(*) FROM Usuarios WHERE " + activo},
                {"productos", "SELECT COUNT(*) FROM Productos"},
                {"proveedores", "SELECT COUNT(*) FROM Proveedores"},
                {"ventas", "SELECT COUNT(*) FROM Ventas"},
                {"compras", "SELECT COUNT(*) FROM Compras"},
                {"cajas", "SELECT COUNT(*) FROM Cajas"},
                {"cajas abiertas", "SELECT COUNT(*) FROM Cajas WHERE fecha_cierre IS NULL"},
                {"promociones", "SELECT COUNT(*) FROM Promociones"},
        }) {
            t.append(pad(c[0])).append(contar(c[1])).append('\n');
        }

        t.append("\nÚltimas ventas\n--------------\n").append(ultimasVentas(producto)).append('\n');
        t.append("\nEl log completo está en el otro archivo del ZIP.\n");
        return t.toString();
    }

    private static boolean esSqlServer(String producto) {
        return producto != null && producto.toLowerCase().contains("sql server");
    }

    private String base(String dato) {
        try {
            return jdbc.execute((java.sql.Connection c) -> "name".equals(dato)
                    ? c.getMetaData().getDatabaseProductName()
                    : c.getMetaData().getDatabaseProductVersion());
        } catch (RuntimeException e) {
            return "(no se pudo leer)";
        }
    }

    private String urlDeLaBase() {
        // La URL configurada es corta y legible; la del driver trae decenas de parámetros por defecto.
        String configurada = entorno.getProperty("spring.datasource.url");
        if (configurada != null && !configurada.isBlank()) {
            return configurada;
        }
        try {
            return jdbc.execute((java.sql.Connection c) -> c.getMetaData().getURL());
        } catch (RuntimeException e) {
            return "(no se pudo leer)";
        }
    }

    private String contar(String sql) {
        try {
            Long n = jdbc.queryForObject(sql, Long.class);
            return String.valueOf(n);
        } catch (RuntimeException e) {
            return "(no disponible)";
        }
    }

    private String ultimasVentas(String producto) {
        String sql = (esSqlServer(producto) ? "SELECT TOP 5 " : "SELECT ")
                + "id_venta, fecha, total, metodo_pago FROM Ventas ORDER BY fecha DESC"
                + (esSqlServer(producto) ? "" : " LIMIT 5");
        try {
            List<String> filas = jdbc.query(sql,
                    (rs, i) -> rs.getLong(1) + " | " + rs.getTimestamp(2) + " | " + rs.getBigDecimal(3) + " | " + rs.getString(4));
            return filas.isEmpty() ? "(sin ventas)" : String.join("\n", filas);
        } catch (RuntimeException e) {
            return "(no disponible)";
        }
    }

    /** Las últimas líneas del log, para ver el error tal cual pasó. */
    private String ultimasLineasDeLog() {
        if (archivoDeLog == null || archivoDeLog.isBlank()) {
            return "(El sistema no está guardando el log en un archivo.)";
        }
        Path ruta = Path.of(archivoDeLog);
        if (!Files.isReadable(ruta)) {
            return "(Todavía no hay archivo de log en " + archivoDeLog + ")";
        }
        try {
            List<String> lineas = Files.readAllLines(ruta, StandardCharsets.UTF_8);
            int desde = Math.max(0, lineas.size() - LINEAS_DE_LOG);
            return "Archivo: " + archivoDeLog + "\n\n" + String.join("\n", lineas.subList(desde, lineas.size()));
        } catch (IOException e) {
            return "(No se pudo leer el log: " + e.getMessage() + ")";
        }
    }

    /** Tapa contraseñas y claves si vinieran dentro de una URL o de un valor. */
    static String enmascarar(String texto) {
        return texto == null ? "" : SECRETO.matcher(texto).replaceAll("$1=***");
    }

    private static String pad(String etiqueta) {
        return String.format("%-20s", etiqueta + ":");
    }

    private void agregar(ZipOutputStream zip, String nombre, String contenido) throws IOException {
        zip.putNextEntry(new ZipEntry(nombre));
        zip.write(contenido.getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
    }
}
