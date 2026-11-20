package org.example.erikiosco.DTO;

import org.springframework.data.domain.Page;

import java.util.List;
import java.util.function.Function;

/** Una página de un listado largo. {@code pagina} empieza en 0. */
public record PaginaDto<T>(List<T> contenido, int pagina, int tamano, long totalElementos, int totalPaginas) {

    public static <E, T> PaginaDto<T> de(Page<E> page, Function<E, T> convertir) {
        return new PaginaDto<>(page.getContent().stream().map(convertir).toList(), page.getNumber(), page.getSize(),
                page.getTotalElements(), page.getTotalPages());
    }
}
