package org.example.erikiosco.entity;

/** Cómo se pagó una compra a un proveedor. Solo el efectivo de la caja mueve la caja. */
public enum FormaPagoCompra {
    /** Se pagó con la plata de la caja abierta: genera un egreso. */
    EFECTIVO_CAJA,
    /** Se pagó por transferencia: no mueve la caja. */
    TRANSFERENCIA,
    /** Otro medio o quedó a cuenta: no mueve la caja. */
    OTRO
}
