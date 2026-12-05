package org.example.erikiosco.controller;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class HealthControllerTest {

    @Test
    void estado_ok_cuandoLaBaseResponde() throws Exception {
        DataSource dataSource = dataSourceQueResponde(true, 1);

        ResponseEntity<Map<String, Object>> respuesta = new HealthController(dataSource).estado();

        assertEquals(HttpStatus.OK, respuesta.getStatusCode());
        assertEquals("ok", respuesta.getBody().get("estado"));
        assertEquals("ok", respuesta.getBody().get("baseDeDatos"));
        assertEquals("Servidor y base de datos funcionando", respuesta.getBody().get("mensaje"));
    }

    @Test
    void estado_error_cuandoNoSePuedeConectarALaBase() throws Exception {
        DataSource dataSource = mock(DataSource.class);
        when(dataSource.getConnection()).thenThrow(new SQLException("sin conexión"));

        ResponseEntity<Map<String, Object>> respuesta = new HealthController(dataSource).estado();

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, respuesta.getStatusCode());
        assertEquals("error", respuesta.getBody().get("estado"));
        assertEquals("error", respuesta.getBody().get("baseDeDatos"));
    }

    @Test
    void estado_error_cuandoLaConsultaNoDevuelveResultado() throws Exception {
        DataSource dataSource = dataSourceQueResponde(false, 0);

        ResponseEntity<Map<String, Object>> respuesta = new HealthController(dataSource).estado();

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, respuesta.getStatusCode());
        assertEquals("error", respuesta.getBody().get("estado"));
    }

    private DataSource dataSourceQueResponde(boolean hayFila, int valor) throws Exception {
        DataSource dataSource = mock(DataSource.class);
        Connection conexion = mock(Connection.class);
        PreparedStatement consulta = mock(PreparedStatement.class);
        ResultSet resultado = mock(ResultSet.class);

        when(dataSource.getConnection()).thenReturn(conexion);
        when(conexion.prepareStatement("SELECT 1")).thenReturn(consulta);
        when(consulta.executeQuery()).thenReturn(resultado);
        when(resultado.next()).thenReturn(hayFila);
        when(resultado.getInt(1)).thenReturn(valor);
        return dataSource;
    }
}
