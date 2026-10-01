package org.example.erikiosco.exception;

/** Se violó una regla de negocio (stock insuficiente, nombre repetido, etc.) → 409. */
public class BusinessException extends RuntimeException {
    public BusinessException(String mensaje) {
        super(mensaje);
    }
}
