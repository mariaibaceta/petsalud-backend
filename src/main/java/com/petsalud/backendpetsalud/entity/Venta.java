package com.petsalud.backendpetsalud.entity;


import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Compra de un cliente. El detalle se carga junto con la venta (EAGER) porque toda respuesta de venta lo
 * incluye, y el total es la suma de los subtotales.
 */
@Entity
@Table(name = "ventas")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Venta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private LocalDateTime fecha;

    private BigDecimal total;

    // Relaciones
    @ManyToOne
    @JoinColumn(name = "usuario_id")
    private Usuario usuario;

    @OneToMany(mappedBy = "venta", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @OrderBy("id")
    private List<DetalleVenta> detalles;

    /** Agrega una línea con el precio vigente del producto, que queda como precio histórico de la venta. */
    public void agregarDetalle(Producto producto, int cantidad) {
        if (detalles == null) {
            detalles = new ArrayList<>();
        }
        detalles.add(DetalleVenta.builder().venta(this).producto(producto).cantidad(cantidad)
                .precioUnitario(producto.getPrecio())
                .subtotal(producto.getPrecio().multiply(BigDecimal.valueOf(cantidad))).build());
    }
}
