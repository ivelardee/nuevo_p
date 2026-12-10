package com.example.acceso.service;

import com.example.acceso.model.MovimientoInventario;
import com.example.acceso.model.Producto;
import com.example.acceso.model.Usuario;
import com.example.acceso.model.Venta;
import com.example.acceso.model.VentaDetalle;
import com.example.acceso.repository.HistorialIngresoRepository;
import com.example.acceso.repository.MovimientoInventarioRepository;
import com.example.acceso.repository.ProductoRepository;
import com.example.acceso.repository.VentaDetalleRepository;
import com.example.acceso.repository.VentaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InventarioServiceTest {

    @Mock private AuditoriaService auditoria;
    @Mock private ProductoRepository productoRepository;
    @Mock private HistorialIngresoRepository historialRepository;
    @Mock private MovimientoInventarioRepository movimientoRepository;
    @Mock private VentaDetalleRepository ventaDetalleRepository;
    @Mock private VentaRepository ventaRepository;
    @Mock private com.example.acceso.repository.UbicacionInventarioRepository ubicaciones;
    @Mock private com.example.acceso.repository.InventarioUbicacionRepository existencias;
    @InjectMocks private InventarioService inventarioService;

    private Producto producto;
    private Usuario usuario;

    @BeforeEach
    void setUp() {
        producto = new Producto();
        producto.setId(1L);
        producto.setNombre("Linaza");
        producto.setStock(10);
        usuario = new Usuario();
        usuario.setNombre("Administrador");
    }

    @Test
    void devolucionAumentaStockYRegistraAuditoria() {
        prepararMovimientoValido();
        MovimientoInventario movimiento = inventarioService.registrarMovimiento(
                1L, "ENTRADA", "DEVOLUCION_CLIENTE", 2, "Producto sin abrir", usuario);

        assertEquals(12, producto.getStock());
        verify(auditoria).registrar(eq(usuario),eq("Movimiento de inventario registrado"),eq("producto/1"),contains("10"),contains("12"));
        assertEquals(10, movimiento.getStockAnterior());
        assertEquals(12, movimiento.getStockPosterior());
        assertEquals("ENTRADA", movimiento.getTipo());
        verify(productoRepository).save(producto);
        verify(movimientoRepository).save(movimiento);
    }

    @Test
    void salidaPorDanioDescuentaStockYRegistraAuditoria() {
        prepararMovimientoValido();

        MovimientoInventario movimiento = inventarioService.registrarMovimiento(
                1L, "SALIDA", "DANIO", 3, "Producto dañado", usuario);

        assertEquals(7, producto.getStock());
        assertEquals(10, movimiento.getStockAnterior());
        assertEquals(7, movimiento.getStockPosterior());
        assertEquals("SALIDA", movimiento.getTipo());
        assertEquals("DANIO", movimiento.getMotivo());
        verify(productoRepository).save(producto);
        verify(movimientoRepository).save(movimiento);
    }

    @Test
    void salidaMayorAlStockEsRechazada() {
        when(productoRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(producto));
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () ->
                inventarioService.registrarMovimiento(1L, "SALIDA", "DANIO", 11, null, usuario));

        assertEquals("La salida supera el stock disponible.", error.getMessage());
        verify(productoRepository, never()).save(any());
        verify(movimientoRepository, never()).save(any());
    }

    @Test
    void compraRegistraEntradaEnHistorialDeMovimientos() {
        when(productoRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(producto));

        inventarioService.ingresarStock(1L, 5, usuario);

        assertEquals(15, producto.getStock());
        verify(movimientoRepository).save(argThat(movimiento ->
                "COMPRA".equals(movimiento.getMotivo())
                        && movimiento.getStockAnterior() == 10
                        && movimiento.getStockPosterior() == 15));
    }

    @Test
    void ventaAnteriorApareceComoSalidaEnHistorial() {
        Venta venta = new Venta();
        venta.setId(20L);
        venta.setEstado("COMPLETADA");
        venta.setFecha(LocalDate.now().minusDays(1));
        venta.setHora("10:30:00");
        venta.setNumeroDocumento("B-00000020");
        venta.setUsuario(usuario);

        VentaDetalle detalle = new VentaDetalle();
        detalle.setVenta(venta);
        detalle.setProducto(producto);
        detalle.setCantidad(3);

        when(movimientoRepository.findByProductoIdOrderByFechaMovimientoDesc(1L)).thenReturn(List.of());
        when(ventaDetalleRepository.findByProductoIdOrderByVentaFechaDescVentaHoraDesc(1L))
                .thenReturn(List.of(detalle));
        when(ventaRepository.findByProductoIdOrderByFechaDescHoraDesc(1L)).thenReturn(List.of());

        List<MovimientoInventario> movimientos = inventarioService.obtenerMovimientos(1L);

        assertEquals(1, movimientos.size());
        assertEquals("SALIDA", movimientos.get(0).getTipo());
        assertEquals("VENTA", movimientos.get(0).getMotivo());
        assertEquals(3, movimientos.get(0).getCantidad());
        assertTrue(movimientos.get(0).getObservacion().contains("B-00000020"));
    }

    private void prepararMovimientoValido() {
        when(productoRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(producto));
        when(movimientoRepository.save(any(MovimientoInventario.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test void ingresoGuardaLoteVencimientoYSincronizaAlmacen() {
        when(productoRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(producto));
        var ubicacion=new com.example.acceso.model.UbicacionInventario();ubicacion.setId(8L);
        when(ubicaciones.findByCodigo(UbicacionInventarioService.CODIGO_ALMACEN_GENERAL)).thenReturn(Optional.of(ubicacion));
        var inv=new com.example.acceso.model.InventarioUbicacion();inv.setStock(10);
        when(existencias.bloquear(1L,8L)).thenReturn(Optional.of(inv));
        int anterior=producto.getStock();LocalDate vence=LocalDate.now().plusYears(1);
        inventarioService.ingresarStock(1L,3,usuario,"L-2026",vence);
        assertEquals(anterior+3,producto.getStock());assertEquals(producto.getStock(),inv.getStock());
        var captor=org.mockito.ArgumentCaptor.forClass(MovimientoInventario.class);verify(movimientoRepository).save(captor.capture());
        assertEquals("L-2026",captor.getValue().getLote());assertEquals(vence,captor.getValue().getFechaVencimiento());
    }
}
