package org.example.erikiosco.exception;

/** Demasiados intentos de login fallidos → 429. */
public class DemasiadosIntentosException extends RuntimeException {
    public DemasiadosIntentosException(String mensaje) {
        super(mensaje);
    }
}
