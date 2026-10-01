package org.example.erikiosco.exception;

/** Credenciales inválidas → 401. */
public class UnauthorizedException extends RuntimeException {
    public UnauthorizedException(String mensaje) {
        super(mensaje);
    }
}
