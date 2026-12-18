package com.petsalud.backendpetsalud.entity;


import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Cita de una mascota con un veterinario.
 * <p>
 * Cada cita dura lo que indica {@code citas.duracion-minutos} (30 por defecto) y no puede superponerse con otra
 * cita no cancelada del mismo veterinario (ver {@code CitaServiceImpl}).
 */
@Entity
@Table(name = "citas")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Cita {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private LocalDateTime fechaHora;

    /** Estado del ciclo de vida: Agendada al crearla; Completada y Cancelada son estados finales. */
    private String estado;

    @Column(length = 300)
    private String motivo;

    // Relaciones
    @ManyToOne
    @JoinColumn(name = "mascota_id")
    private Mascota mascota;

    @ManyToOne
    @JoinColumn(name = "veterinario_id")
    private Usuario veterinario;
}
