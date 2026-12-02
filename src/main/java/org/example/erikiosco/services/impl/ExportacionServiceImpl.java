package org.example.erikiosco.services.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.erikiosco.exception.BusinessException;
import org.example.erikiosco.services.AuditoriaService;
import org.example.erikiosco.services.ExportacionService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Arma un ZIP con un CSV por tabla, más un instructivo. Los nombres de tabla y de columna salen de una
 * lista fija en el código (nunca de lo que manda el cliente), así que no hay forma de inyectar SQL.
 *
 * <p>Los números llevan coma decimal y el separador es ";", que es lo que abre bien Excel en español.
 * Es un archivo de consulta (para el dueño o el contador), no un formato para volver a importar.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ExportacionServiceImpl implements ExportacionService {

    private static final DateTimeFormatter SELLO = DateTimeFormatter.ofPattern("yyyyMMdd-HHmm");

    /** Tablas a exportar, en un orden que se lee fácil. En Usuarios no van los hashes. */
    private static final List<Tabla> TABLAS = List.of(
            new Tabla("Usuarios", "id_usuario, nombre, rol, activo"),
            new Tabla("Proveedores", "*"),
            new Tabla("Productos", "*"),
            new Tabla("Promociones", "*"),
            new Tabla("PromocionProductos", "*"),
            new Tabla("Compras", "*"),
            new Tabla("DetalleCompras", "*"),
            new Tabla("Cajas", "*"),
            new Tabla("MovimientosCaja", "*"),
            new Tabla("Ventas", "*"),
            new Tabla("DetalleVentas", "*"),
            new Tabla("Auditoria", "*")
    );

    private record Tabla(String nombre, String columnas) {
    }

    private final JdbcTemplate jdbc;
    private final AuditoriaService auditoria;

    @Override
    public byte[] respaldoCsv() {
        ByteArrayOutputStream salida = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(salida, StandardCharsets.UTF_8)) {
            for (Tabla tabla : TABLAS) {
                agregar(zip, tabla.nombre() + ".csv", csvDe(tabla));
            }
            agregar(zip, "LEEME.txt", instructivo());
        } catch (IOException e) {
            log.error("No se pudo armar el respaldo", e);
            throw new BusinessException("No se pudo armar el respaldo: " + e.getMessage());
        }
        auditoria.registrar("DESCARGAR_RESPALDO", "Base", null, "Se descargó un respaldo en CSV");
        return salida.toByteArray();
    }

    private String csvDe(Tabla tabla) {
        List<Map<String, Object>> filas = jdbc.queryForList("SELECT " + tabla.columnas() + " FROM " + tabla.nombre());
        StringBuilder csv = new StringBuilder();

        if (filas.isEmpty()) {
            csv.append("(sin datos)\n");
            return csv.toString();
        }

        csv.append(String.join(";", filas.get(0).keySet())).append('\n');
        for (Map<String, Object> fila : filas) {
            boolean primero = true;
            for (Object valor : fila.values()) {
                if (!primero) {
                    csv.append(';');
                }
                csv.append(celda(valor));
                primero = false;
            }
            csv.append('\n');
        }
        return csv.toString();
    }

    /** Escapa una celda: comillas dobles si tiene separador, comillas o saltos de línea. */
    static String celda(Object valor) {
        if (valor == null) {
            return "";
        }
        String texto;
        if (valor instanceof BigDecimal d) {
            texto = d.toPlainString().replace('.', ',');
        } else if (valor instanceof Double || valor instanceof Float) {
            texto = BigDecimal.valueOf(((Number) valor).doubleValue()).toPlainString().replace('.', ',');
        } else if (valor instanceof Boolean b) {
            texto = b ? "si" : "no";
        } else {
            // Texto y fechas tal cual: cambiar puntos acá rompería nombres como "gaseosa 1.5 l".
            texto = String.valueOf(valor);
        }
        if (texto.contains(";") || texto.contains("\"") || texto.contains("\n") || texto.contains("\r")) {
            return '"' + texto.replace("\"", "\"\"") + '"';
        }
        return texto;
    }

    private void agregar(ZipOutputStream zip, String nombre, String contenido) throws IOException {
        zip.putNextEntry(new ZipEntry(nombre));
        zip.write(contenido.getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
    }

    private String instructivo() {
        return """
                Respaldo de EriKiosco
                =====================

                Fecha: %s

                Qué es esto
                -----------
                Cada archivo .csv es una tabla del sistema. Se abren con Excel, LibreOffice o Google Sheets
                (en Excel: Datos > Obtener datos > Desde texto/CSV, separador ";").

                Separador: ";". Los decimales usan coma y las fechas van como AAAA-MM-DD HH:MM:SS.

                Qué NO es
                ---------
                Esto no reemplaza a la copia de seguridad de la base de datos. Para volver atrás después
                de un problema hay que restaurar la base desde el panel del proveedor (en la nube) o con
                el archivo .bak del servidor (en una PC). Guardá este ZIP igual: sirve como copia de
                consulta y para el contador.

                Ante cualquier duda, escribile a quien te instaló el sistema.
                """.formatted(LocalDateTime.now().format(SELLO));
    }
}
