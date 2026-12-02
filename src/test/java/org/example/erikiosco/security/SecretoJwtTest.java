package org.example.erikiosco.security;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SecretoJwtTest {

    private static final Duration DOCE_HORAS = Duration.ofHours(12);
    private static final String CLAVE = Base64.getEncoder().encodeToString("0123456789abcdef0123456789abcdef".getBytes(StandardCharsets.UTF_8));

    @TempDir
    Path carpeta;

    @Test
    void siEstaConfigurada_laUsaYNoEscribeArchivos() {
        Path archivo = carpeta.resolve("jwt-secret.txt");

        SecretoJwt secreto = new SecretoJwt(new JwtProperties(CLAVE, DOCE_HORAS), archivo.toString());

        assertEquals(CLAVE, Base64.getEncoder().encodeToString(secreto.clave().getEncoded()));
        assertFalse(Files.exists(archivo));
    }

    @Test
    void siNoEstaConfigurada_generaUnaYLaReutilizaAlReiniciar() throws Exception {
        Path archivo = carpeta.resolve("logs").resolve("jwt-secret.txt");

        SecretoJwt primera = new SecretoJwt(new JwtProperties("", DOCE_HORAS), archivo.toString());
        String generada = Base64.getEncoder().encodeToString(primera.clave().getEncoded());

        assertTrue(Files.exists(archivo));
        assertEquals(generada, Files.readString(archivo, StandardCharsets.UTF_8).trim());

        SecretoJwt despuesDeReiniciar = new SecretoJwt(new JwtProperties(null, DOCE_HORAS), archivo.toString());
        assertEquals(generada, Base64.getEncoder().encodeToString(despuesDeReiniciar.clave().getEncoded()));
    }

    @Test
    void rechazaUnaClaveQueNoEsBase64() {
        SecretoJwt secreto = new SecretoJwt(new JwtProperties("no-es-base64!", DOCE_HORAS), carpeta.resolve("x.txt").toString());

        assertThrows(IllegalStateException.class, secreto::clave);
    }

    @Test
    void rechazaUnaClaveDeMenosDe32Bytes() {
        String corta = Base64.getEncoder().encodeToString("corta".getBytes(StandardCharsets.UTF_8));
        SecretoJwt secreto = new SecretoJwt(new JwtProperties(corta, DOCE_HORAS), carpeta.resolve("x.txt").toString());

        assertThrows(IllegalStateException.class, secreto::clave);
    }
}
