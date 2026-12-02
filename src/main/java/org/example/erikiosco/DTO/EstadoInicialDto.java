package org.example.erikiosco.DTO;

/** Si la base todavía no tiene usuarios, la pantalla de login tiene que ofrecer crear el primer ADMIN. */
public record EstadoInicialDto(boolean requiereAdmin) {
}
