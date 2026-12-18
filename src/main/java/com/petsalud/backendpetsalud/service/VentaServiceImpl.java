package com.petsalud.backendpetsalud.service;

import com.petsalud.backendpetsalud.entity.DetalleVenta;
import com.petsalud.backendpetsalud.entity.Producto;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.entity.Venta;
import com.petsalud.backendpetsalud.exception.RecursoNoEncontradoException;
import com.petsalud.backendpetsalud.exception.ReglaNegocioException;
import com.petsalud.backendpetsalud.repository.ProductoRepository;
import com.petsalud.backendpetsalud.repository.UsuarioRepository;
import com.petsalud.backendpetsalud.repository.VentaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Implementación de {@link VentaService}: venta transaccional con validación previa del stock (D6) y
 * precio histórico en cada línea.
 */
@Service
public class VentaServiceImpl implements VentaService {

    private final VentaRepository ventaRepository;
    private final UsuarioRepository usuarioRepository;
    private final ProductoRepository productoRepository;

    /** Crea el servicio con sus dependencias, inyectadas por Spring. */
    public VentaServiceImpl(VentaRepository ventaRepository, UsuarioRepository usuarioRepository, ProductoRepository productoRepository) {
        this.ventaRepository = ventaRepository;
        this.usuarioRepository = usuarioRepository;
        this.productoRepository = productoRepository;
    }

    /**
     * Valida el stock de todas las líneas antes de descontar; además es transaccional (atomicidad en la BD).
     * Un ID repetido en la lista significa varias unidades del mismo producto.
     */
    @Override
    @Transactional
    public Venta realizarVenta(Long usuarioId, List<Long> productosIds) {
        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Usuario no encontrado"));

        Map<Long, Long> cantidades = productosIds.stream()
                .collect(Collectors.groupingBy(Function.identity(), LinkedHashMap::new, Collectors.counting()));
        Map<Long, Producto> productos = productoRepository.findAllById(cantidades.keySet()).stream()
                .collect(Collectors.toMap(Producto::getId, Function.identity()));
        if (productos.size() != cantidades.size()) {
            throw new RecursoNoEncontradoException("Algunos productos no fueron encontrados");
        }

        // D6: primero se valida el stock de TODAS las líneas; recién entonces se descuenta.
        // Así una venta rechazada no deja ningún producto modificado (ni en memoria ni en la BD).
        for (Map.Entry<Long, Long> linea : cantidades.entrySet()) {
            Producto producto = productos.get(linea.getKey());
            if (stockDe(producto) < linea.getValue()) {
                throw new ReglaNegocioException("Stock insuficiente para el producto " + producto.getNombre());
            }
        }

        Venta venta = Venta.builder()
                .usuario(usuario)
                .fecha(LocalDateTime.now())
                .build();
        for (Map.Entry<Long, Long> linea : cantidades.entrySet()) {
            Producto producto = productos.get(linea.getKey());
            int cantidad = linea.getValue().intValue();
            producto.setStock(stockDe(producto) - cantidad);
            venta.agregarDetalle(producto, cantidad);
        }
        venta.setTotal(venta.getDetalles().stream().map(DetalleVenta::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add));
        return ventaRepository.save(venta);
    }

    private static int stockDe(Producto producto) {
        return producto.getStock() == null ? 0 : producto.getStock();
    }

    @Override
    public Optional<Venta> obtenerVentaPorId(Long id) {
        return ventaRepository.findById(id);
    }

    @Override
    public List<Venta> listarVentasPorUsuario(Long usuarioId) {
        return ventaRepository.findByUsuarioId(usuarioId);
    }

    @Override
    public Page<Venta> listarTodasLasVentas(Pageable pagina) {
        return ventaRepository.findAll(pagina);
    }
}
