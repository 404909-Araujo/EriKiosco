package org.example.erikiosco.DTO;

import java.math.BigDecimal;

/** Lo comprado a un proveedor en un período. */
public record TotalPorProveedorDto(
        Long proveedorId,
        String proveedorNombre,
        long cantidad,
        BigDecimal total
) {
}
