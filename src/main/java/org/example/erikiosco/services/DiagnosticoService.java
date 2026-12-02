package org.example.erikiosco.services;

/**
 * Arma un ZIP con la información que hace falta para revisar un problema sin acceso a la máquina:
 * versión, base, cantidades, configuración sin secretos y las últimas líneas del log.
 */
public interface DiagnosticoService {

    /** El ZIP listo para descargar. */
    byte[] generar();
}
