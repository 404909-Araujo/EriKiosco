package org.example.erikiosco.controller;

import org.example.erikiosco.util.VersionApp;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Para saber si el servidor y la base están funcionando. Lo usa el monitoreo externo
 * (ver docs/MONITOREO.md) y la pantalla de Ayuda. ("/" queda para la aplicación web.)
 */
@RestController
public class HealthController {

    private static final Logger log = LoggerFactory.getLogger(HealthController.class);
    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    /** Si la consulta tarda más que esto, se considera que la base no responde. */
    private static final int SEGUNDOS_MAXIMOS_BASE = 3;

    private final DataSource dataSource;

    public HealthController(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    /**
     * Estado completo: responde 200 si el servidor y la base funcionan, y 503 si la base no responde.
     * No devuelve datos del negocio ni detalles del error, así puede quedar público.
     */
    @GetMapping("/estado")
    public ResponseEntity<Map<String, Object>> estado() {
        long inicio = System.nanoTime();
        boolean baseOk = probarBase();
        long milisegundos = (System.nanoTime() - inicio) / 1_000_000;

        Map<String, Object> datos = new LinkedHashMap<>();
        datos.put("estado", baseOk ? "ok" : "error");
        datos.put("mensaje", baseOk
                ? "Servidor y base de datos funcionando"
                : "El servidor responde pero la base de datos no");
        datos.put("version", VersionApp.version());
        datos.put("baseDeDatos", baseOk ? "ok" : "error");
        datos.put("tiempoBaseMs", milisegundos);
        datos.put("horaDelServidor", LocalDateTime.now().format(HORA));

        return ResponseEntity.status(baseOk ? HttpStatus.OK : HttpStatus.SERVICE_UNAVAILABLE).body(datos);
    }

    /** Versión que está corriendo (la muestra la app y sirve para soporte). */
    @GetMapping("/estado/version")
    public Map<String, String> version() {
        Map<String, String> datos = new LinkedHashMap<>();
        datos.put("version", VersionApp.version());
        datos.put("horaDelServidor", LocalDateTime.now().format(HORA));
        return datos;
    }

    private boolean probarBase() {
        try (Connection conexion = dataSource.getConnection();
             PreparedStatement consulta = conexion.prepareStatement("SELECT 1")) {
            consulta.setQueryTimeout(SEGUNDOS_MAXIMOS_BASE);
            try (ResultSet resultado = consulta.executeQuery()) {
                return resultado.next() && resultado.getInt(1) == 1;
            }
        } catch (Exception e) {
            // el detalle queda en el log de la app (sirve para el diagnóstico), no en la respuesta pública
            log.warn("La base de datos no respondió al chequeo de estado: {}", e.getMessage());
            return false;
        }
    }
}
