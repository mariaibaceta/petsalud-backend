package com.petsalud.backendpetsalud.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;

/**
 * Mascota de un cliente. Sus citas y expedientes se mapean sin cascada, para que el historial clínico no se
 * pierda al eliminarla (D5).
 */
@Entity
@Table(name = "mascotas")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Mascota {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(length = 50)
    private String nombre;

    @Column(length = 30)
    private String especie;

    @Column(length = 50)
    private String raza;

    private LocalDate fechaNacimiento;

    @Column(length = 1)
    private String sexo;

    // Relaciones
    @ManyToOne
    @JoinColumn(name = "usuario_id")
    private Usuario propietario;

    // D5: sin cascada. El historial clínico (citas y expedientes) no se borra junto con la mascota.
    @OneToMany(mappedBy = "mascota")
    private List<Cita> citas;

    @OneToMany(mappedBy = "mascota")
    private List<ExpedienteMedico> expedientesMedicos;
}
