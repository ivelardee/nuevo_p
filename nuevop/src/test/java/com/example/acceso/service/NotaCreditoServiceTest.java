package com.example.acceso.service;

import com.example.acceso.model.*;
import com.example.acceso.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class NotaCreditoServiceTest {
    NotaCreditoRepository notas = mock(NotaCreditoRepository.class);
    VentaRepository ventas = mock(VentaRepository.class);
    VentaDetalleRepository detalles = mock(VentaDetalleRepository.class);
    ProductoRepository productos = mock(ProductoRepository.class);
    MovimientoInventarioRepository movimientos = mock(MovimientoInventarioRepository.class);
    InventarioService inventario = mock(InventarioService.class);
    NotaCreditoService servicio = new NotaCreditoService(notas, ventas, detalles, productos,
            movimientos, mock(VentaCreditoRepository.class));
    Venta venta;
    Producto producto;

    @BeforeEach void preparar() {
        venta = new Venta(); venta.setId(1L); venta.setTotal(80.0);
        producto = new Producto(); producto.setId(5L); producto.setStock(0);
        when(ventas.findById(1L)).thenReturn(Optional.of(venta));
        when(productos.findByIdForUpdate(5L)).thenReturn(Optional.of(producto));
        when(notas.save(any())).thenAnswer(i -> i.getArgument(0));
        when(detalles.findByVenta(venta)).thenReturn(List.of(linea(10L, 2, 50.0)));
        ReflectionTestUtils.setField(servicio, "inventarioService", inventario);
    }
    VentaDetalle linea(Long id, int cantidad, double precio) {
        VentaDetalle d = new VentaDetalle(); d.setId(id); d.setProducto(producto);
        d.setCantidad(cantidad); d.setPrecioUnitario(precio); return d;
    }
    NotaCredito emitir(NotaCreditoService.ItemReversion... items) {
        return servicio.emitir(1L, "07", "Devolucion del cliente", List.of(items), new Usuario());
    }
    @Test void devolucionTotalRespetaDescuentoYReponeStock() {
        NotaCredito nota = emitir(new NotaCreditoService.ItemReversion(10L, 2, "STOCK"));
        assertEquals(80.0, nota.getTotal()); assertEquals("TOTAL", nota.getAlcance());
        assertEquals(40.0, nota.getDetalles().getFirst().getPrecioUnitario());
        assertEquals(2, producto.getStock()); verify(inventario).sincronizarGeneral(producto);
    }
    @Test void devolucionParcialAplicaDescuentoProporcional() {
        NotaCredito nota = emitir(new NotaCreditoService.ItemReversion(10L, 1, "SIN_RETORNO"));
        assertEquals(40.0, nota.getTotal()); assertEquals("PARCIAL", nota.getAlcance());
        verifyNoInteractions(inventario, movimientos);
    }
    @Test void repetidosSeRechazanAntesDeReponerStock() {
        var item = new NotaCreditoService.ItemReversion(10L, 2, "STOCK");
        assertThrows(IllegalArgumentException.class, () -> emitir(item, item));
        assertEquals(0, producto.getStock());
        verifyNoInteractions(productos, movimientos, inventario); verify(notas, never()).save(any());
    }
    @Test void cantidadesAcumuladasNoPuedenSimularDevolucionTotal() {
        when(detalles.findByVenta(venta)).thenReturn(List.of(linea(10L, 1, 50), linea(11L, 1, 50)));
        var item = new NotaCreditoService.ItemReversion(10L, 1, "STOCK");
        assertThrows(IllegalArgumentException.class, () -> emitir(item, item));
        verifyNoInteractions(productos, movimientos, inventario);
    }
    @Test void repartoDeCentimosConservaExactamenteElTotalPagado() {
        venta.setTotal(0.10);
        when(detalles.findByVenta(venta)).thenReturn(List.of(linea(10L, 1, 1), linea(11L, 1, 1), linea(12L, 1, 1)));
        NotaCredito nota = emitir(new NotaCreditoService.ItemReversion(10L, 1, "SIN_RETORNO"),
                new NotaCreditoService.ItemReversion(11L, 1, "SIN_RETORNO"),
                new NotaCreditoService.ItemReversion(12L, 1, "SIN_RETORNO"));
        assertEquals(0.10, nota.getTotal()); assertEquals("TOTAL", nota.getAlcance());
    }
    @Test void ofertaPorCantidadSeDevuelveAlImportePagado() {
        venta.setTotal(32.0);
        when(detalles.findByVenta(venta)).thenReturn(List.of(linea(10L, 3, 12)));
        assertEquals(32.0, emitir(new NotaCreditoService.ItemReversion(10L, 3, "SIN_RETORNO")).getTotal());
    }
}
