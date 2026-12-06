package org.example.erikiosco.entity;

/** Por qué se descuenta stock sin una venta. */
public enum MotivoAjusteStock {
    /** Lo retiró el dueño para uso personal. */
    CONSUMO_PROPIO("Consumo propio"),
    /** Se rompió o se perdió. */
    ROTURA("Rotura o merma"),
    /** Venció. */
    VENCIMIENTO("Vencimiento"),
    /** Otro motivo, se explica en el detalle. */
    OTRO("Otro");

    private final String etiqueta;

    MotivoAjusteStock(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}
