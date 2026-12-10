package com.example.acceso.service;
import com.example.acceso.dto.CompraDetalleDTO;

import com.example.acceso.model.*;
import com.example.acceso.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CompraServiceTest {
    @Mock AuditoriaService auditoria;
    @Mock CompraRepository compraRepository;
    @Mock ProveedorRepository proveedorRepository;
    @Mock ProductoRepository productoRepository;
    @Mock InventarioService inventarioService;
    @InjectMocks CompraService compraService;

    private Proveedor proveedor;
    private Producto producto;
    private Usuario usuario;

    @BeforeEach
    void preparar() {
        org.springframework.test.util.ReflectionTestUtils.setField(compraService,"auditoria",auditoria);
        proveedor = new Proveedor();
        proveedor.setId(1L);
        proveedor.setActivo(true);
        producto = new Producto();
        producto.setId(2L);
        producto.setNombre("Linaza");
        producto.setEstado(1);
        producto.setStock(10);
        producto.setProveedor(proveedor);
        usuario = new Usuario();
        usuario.setId(3L);
        when(proveedorRepository.findById(1L)).thenReturn(Optional.of(proveedor));
        when(compraRepository.existsByNumeroComprobante("F001-1")).thenReturn(false);
    }

    @Test
    void registrarCompraIngresaStockYCalculaTotal() {
        CompraDetalleDTO detalle = detalle(2, 5.50);
        when(productoRepository.findById(2L)).thenReturn(Optional.of(producto));
        when(compraRepository.save(any(Compra.class))).thenAnswer(i -> i.getArgument(0));

        Compra compra = compraService.registrar(1L, "f001-1", List.of(detalle), usuario);

        assertEquals(10, producto.getStock());
        assertEquals(11.0, compra.getTotal());
        verify(auditoria).registrar(eq(usuario),eq("Compra registrada"),anyString(),isNull(),contains("Linaza"));
        assertEquals(1, compra.getDetalles().size());
        verify(inventarioService).ingresarStock(2L, 2, usuario, "LOTE-1", java.time.LocalDate.now().plusYears(1));
        verify(productoRepository, never()).save(any());
    }

    @Test
    void cantidadInvalidaNoModificaStock() {
        CompraDetalleDTO detalle = detalle(0, 5.50);

        assertThrows(IllegalArgumentException.class,
                () -> compraService.registrar(1L, "F001-1", List.of(detalle), usuario));

        assertEquals(10, producto.getStock());
        verify(productoRepository, never()).save(any());
        verify(compraRepository, never()).save(any());
    }

    @Test
    void rechazaProductoDeOtroProveedor() {
        CompraDetalleDTO detalle = detalle(2, 5.50);
        Proveedor otroProveedor = new Proveedor();
        otroProveedor.setId(9L);
        producto.setProveedor(otroProveedor);
        when(productoRepository.findById(2L)).thenReturn(Optional.of(producto));

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> compraService.registrar(1L, "F001-1", List.of(detalle), usuario));

        assertTrue(error.getMessage().contains("no pertenece al proveedor"));
        verify(inventarioService, never()).ingresarStock(anyLong(), anyInt(), any());
        verify(compraRepository, never()).save(any());
    }

    @Test
    void detallePosteriorInvalidoNoModificaProductosYaValidados() {
        CompraDetalleDTO valido = detalle(2, 5.50);
        CompraDetalleDTO invalido = detalle(1, 3.00);
        invalido.setProductoId(4L);
        Producto inactivo = new Producto();
        inactivo.setId(4L);
        inactivo.setNombre("Producto inactivo");
        inactivo.setEstado(0);
        inactivo.setStock(5);
        inactivo.setProveedor(proveedor);
        when(productoRepository.findById(2L)).thenReturn(Optional.of(producto));
        when(productoRepository.findById(4L)).thenReturn(Optional.of(inactivo));

        assertThrows(IllegalArgumentException.class,
                () -> compraService.registrar(1L, "F001-1", List.of(valido, invalido), usuario));

        assertEquals(10, producto.getStock());
        assertEquals(5, inactivo.getStock());
        verify(productoRepository, never()).save(any());
    }

    private CompraDetalleDTO detalle(int cantidad, double costo) {
        CompraDetalleDTO detalle = new CompraDetalleDTO();
        detalle.setLote("LOTE-1");
        detalle.setFechaVencimiento(java.time.LocalDate.now().plusYears(1));
        detalle.setProductoId(2L);
        detalle.setCantidad(cantidad);
        detalle.setCostoUnitario(costo);
        return detalle;
    }
}
