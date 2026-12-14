package com.petsalud.backendpetsalud.hateoas;

import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.IanaLinkRelations;
import org.springframework.http.ResponseEntity;

/** Respuestas HTTP comunes de los controladores. */
public final class Respuestas {

    private Respuestas() {
    }

    /** 201 Created: la cabecera Location es el mismo enlace self del recurso creado. */
    public static <T> ResponseEntity<EntityModel<T>> creado(EntityModel<T> modelo) {
        return ResponseEntity.created(modelo.getRequiredLink(IanaLinkRelations.SELF).toUri()).body(modelo);
    }
}
