package org.example.erikiosco.DTO;

import lombok.Data;

@Data
public class ProveedoresDto {
    private Long id;
    private String nombre;
    private String telefono;
    private String email;
    private String direccion;
    private Boolean activo;
}
