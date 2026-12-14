package com.petsalud.backendpetsalud.unitarias.venta;

import com.petsalud.backendpetsalud.entity.DetalleVenta;
import com.petsalud.backendpetsalud.entity.Producto;
import com.petsalud.backendpetsalud.entity.Rol;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.entity.Venta;
import com.petsalud.backendpetsalud.exception.RecursoNoEncontradoException;
import com.petsalud.backendpetsalud.exception.ReglaNegocioException;
import com.petsalud.backendpetsalud.repository.ProductoRepository;
import com.petsalud.backendpetsalud.repository.UsuarioRepository;
import com.petsalud.backendpetsalud.repository.VentaRepository;
import com.petsalud.backendpetsalud.service.VentaServiceImpl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Pruebas unitarias de {@link VentaServiceImpl}: cálculo del total, vínculo con cliente y productos,
 * y control de stock. El stock se descuenta sobre las entidades (JPA lo persiste por dirty checking),
 * por eso se verifica en los objetos {@link Producto} y no con un {@code save} del producto.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("Venta: pruebas unitarias del servicio")
class VentaServiceTest {

    @Mock
    private VentaRepository ventaRepository;
    @Mock
    private UsuarioRepository usuarioRepository;
    @Mock
    private ProductoRepository productoRepository;

    @InjectMocks
    private VentaServiceImpl servicio;

    private final Usuario bruno = Usuario.builder().id(4L).email("bruno@cliente.cl").nombre("Bruno").rol(Rol.CLIENTE).build();

    private static Producto producto(Long id, String precio, int stock) {
        return Producto.builder().id(id).nombre("Producto " + id).precio(new BigDecimal(precio)).stock(stock)
                .categoria("Alimentos").build();
    }

    @Test
    @DisplayName("Éxito: venta de varios productos → total = suma de precios, stock descontado, vínculos correctos")
    void variosProductos() {
        Producto alimento = producto(1L, "45990", 20);
        Producto collar = producto(2L, "5990", 10);
        when(usuarioRepository.findById(4L)).thenReturn(Optional.of(bruno));
        when(productoRepository.findAllById(any())).thenReturn(List.of(alimento, collar));
        when(ventaRepository.save(any(Venta.class))).thenAnswer(returnsFirstArg());

        Venta venta = servicio.realizarVenta(4L, List.of(1L, 2L));

        assertThat(venta.getTotal()).as("total").isEqualByComparingTo("51980");
        assertThat(venta.getUsuario()).as("cliente de la venta").isSameAs(bruno);
        assertThat(venta.getDetalles()).as("productos vendidos").extracting(DetalleVenta::getProducto)
                .containsExactly(alimento, collar);
        assertThat(venta.getDetalles()).as("cada línea pertenece a la venta")
                .allSatisfy(linea -> assertThat(linea.getVenta()).isSameAs(venta));
        assertThat(venta.getFecha()).as("fecha asignada").isNotNull();
        assertThat(alimento.getStock()).isEqualTo(19);
        assertThat(collar.getStock()).isEqualTo(9);
    }

    @Test
    @DisplayName("Éxito: un ID repetido cuenta como varias unidades (total y stock correctos)")
    void idRepetido() {
        Producto alimento = producto(1L, "45990", 20);
        Producto collar = producto(2L, "5990", 10);
        when(usuarioRepository.findById(4L)).thenReturn(Optional.of(bruno));
        when(productoRepository.findAllById(any())).thenReturn(List.of(alimento, collar));
        when(ventaRepository.save(any(Venta.class))).thenAnswer(returnsFirstArg());

        Venta venta = servicio.realizarVenta(4L, List.of(1L, 2L, 1L));

        assertThat(venta.getTotal()).isEqualByComparingTo("97970");
        assertThat(venta.getDetalles()).as("una línea por producto").hasSize(2);
        assertThat(venta.getDetalles().get(0).getCantidad()).isEqualTo(2);
        assertThat(venta.getDetalles().get(0).getPrecioUnitario()).isEqualByComparingTo("45990");
        assertThat(venta.getDetalles().get(0).getSubtotal()).isEqualByComparingTo("91980");
        assertThat(alimento.getStock()).as("dos unidades del producto 1").isEqualTo(18);
        assertThat(collar.getStock()).isEqualTo(9);
    }

    @Test
    @DisplayName("Límite: stock exactamente igual a lo pedido → se vende y el stock queda en 0")
    void stockExacto() {
        Producto antiparasitario = producto(3L, "8990", 2);
        when(usuarioRepository.findById(4L)).thenReturn(Optional.of(bruno));
        when(productoRepository.findAllById(any())).thenReturn(List.of(antiparasitario));
        when(ventaRepository.save(any(Venta.class))).thenAnswer(returnsFirstArg());

        Venta venta = servicio.realizarVenta(4L, List.of(3L, 3L));

        assertThat(antiparasitario.getStock()).isZero();
        assertThat(venta.getTotal()).isEqualByComparingTo("17980");
    }

    @Test
    @DisplayName("Error: stock insuficiente en el 2.º producto → ReglaNegocioException y NINGÚN stock modificado")
    void stockInsuficienteNoModificaNada() {
        Producto alimento = producto(1L, "45990", 20);
        Producto agotado = producto(2L, "5990", 0);
        when(usuarioRepository.findById(4L)).thenReturn(Optional.of(bruno));
        when(productoRepository.findAllById(any())).thenReturn(List.of(alimento, agotado));

        assertThatThrownBy(() -> servicio.realizarVenta(4L, List.of(1L, 2L)))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("Stock insuficiente");
        assertThat(alimento.getStock()).as("el producto 1 no debe descontarse si la venta se rechaza").isEqualTo(20);
        assertThat(agotado.getStock()).isZero();
        verify(ventaRepository, never()).save(any());
    }

    @Test
    @DisplayName("Límite: un producto con stock sin informar (null) se trata como 0 y no se vende")
    void stockNulo() {
        Producto sinStock = producto(5L, "1990", 0);
        sinStock.setStock(null);
        when(usuarioRepository.findById(4L)).thenReturn(Optional.of(bruno));
        when(productoRepository.findAllById(any())).thenReturn(List.of(sinStock));

        assertThatThrownBy(() -> servicio.realizarVenta(4L, List.of(5L))).isInstanceOf(ReglaNegocioException.class);
        verify(ventaRepository, never()).save(any());
    }

    @Test
    @DisplayName("Error: producto inexistente → RecursoNoEncontradoException")
    void productoInexistente() {
        when(usuarioRepository.findById(4L)).thenReturn(Optional.of(bruno));
        when(productoRepository.findAllById(any())).thenReturn(List.of(producto(1L, "45990", 20)));

        assertThatThrownBy(() -> servicio.realizarVenta(4L, List.of(1L, 99L)))
                .isInstanceOf(RecursoNoEncontradoException.class)
                .hasMessage("Algunos productos no fueron encontrados");
        verify(ventaRepository, never()).save(any());
    }

    @Test
    @DisplayName("Error: usuario inexistente → RecursoNoEncontradoException y no se consultan productos")
    void usuarioInexistente() {
        when(usuarioRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.realizarVenta(99L, List.of(1L)))
                .isInstanceOf(RecursoNoEncontradoException.class)
                .hasMessage("Usuario no encontrado");
        verify(productoRepository, never()).findAllById(any());
        verify(ventaRepository, never()).save(any());
    }
}
