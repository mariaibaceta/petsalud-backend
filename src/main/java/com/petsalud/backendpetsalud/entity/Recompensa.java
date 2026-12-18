package com.petsalud.backendpetsalud.entity;


import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Movimiento de puntos de un cliente: una acumulación o un canje. El saldo no se guarda; se calcula sumando los
 * movimientos.
 */
@Entity
@Table(name = "recompensas")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Recompensa {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Siempre positivo: el signo lo da el tipo de movimiento. */
    private Integer puntos;

    /** Los registros anteriores a la semana 8 no tienen tipo (null) y equivalen a una ACUMULACION. */
    @Enumerated(EnumType.STRING)
    private TipoMovimiento tipo;

    @Column(length = 200)
    private String descripcion;

    private LocalDateTime fecha;

    // Relaciones
    @ManyToOne
    @JoinColumn(name = "usuario_id")
    private Usuario usuario;
}
