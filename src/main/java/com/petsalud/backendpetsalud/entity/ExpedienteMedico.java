package com.petsalud.backendpetsalud.entity;


import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Registro clínico de una atención: descripción, diagnóstico, tratamiento y observaciones.
 * <p>
 * Es información sensible: un CLIENTE solo ve los registros de sus mascotas. La fecha la asigna el servidor.
 */
@Entity
@Table(name = "expedientes_medicos")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExpedienteMedico {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private LocalDateTime fecha;

    @Column(length = 500)
    private String descripcion;

    @Column(length = 500)
    private String diagnostico;

    @Column(length = 500)
    private String tratamiento;
    @Column(length = 500)
    private String observaciones;

    // Relaciones
    @ManyToOne
    @JoinColumn(name = "mascota_id")
    private Mascota mascota;

    @ManyToOne
    @JoinColumn(name = "veterinario_id")
    private Usuario veterinario;
}
