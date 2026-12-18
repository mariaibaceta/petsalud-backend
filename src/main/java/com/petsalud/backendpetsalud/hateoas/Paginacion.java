package com.petsalud.backendpetsalud.hateoas;

import java.util.List;

import org.springframework.data.domain.Pageable;

import com.petsalud.backendpetsalud.exception.ReglaNegocioException;

/** Restringe los campos de ordenamiento: sin esto se podría ordenar por datos sensibles (p. ej. veterinario.password). */
public final class Paginacion {

    private Paginacion() {
    }

    /**
     * Comprueba que la página solo pida ordenar por campos permitidos.
     *
     * @param pagina página solicitada
     * @param camposPermitidos campos por los que se puede ordenar
     * @return la misma página, si es válida
     * @throws ReglaNegocioException si pide ordenar por otro campo (400)
     */
    public static Pageable validar(Pageable pagina, String... camposPermitidos) {
        List<String> permitidos = List.of(camposPermitidos);
        if (pagina.getSort().stream().anyMatch(orden -> !permitidos.contains(orden.getProperty()))) {
            throw new ReglaNegocioException("Solo se puede ordenar por: " + String.join(", ", permitidos));
        }
        return pagina;
    }
}
