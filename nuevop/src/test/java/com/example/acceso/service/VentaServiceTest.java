package com.example.acceso.service;
import com.example.acceso.dto.DetalleVentaDTO;

import com.example.acceso.model.*;
import com.example.acceso.repository.*;
import static org.mockito.Mockito.*;
import com.example.acceso.repository.ClienteRepository;
import com.example.acceso.repository.MovimientoInventarioRepository;
import com.example.acceso.repository.ProductoRepository;
import com.example.acceso.repository.SerieComprobanteRepository;
import com.example.acceso.repository.VentaDetalleRepository;
import com.example.acceso.repository.VentaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class VentaServiceTest {
    @Test
    void rechazaCreditoAntesDeModificarStockOVentas() {
        assertThrows(IllegalArgumentException.class, () -> ventaService.registrarVentaCompleta(
                null, 1L, "", "", "CREDITO", List.of(), "NINGUNO", 0.0));
        verifyNoInteractions(ventaRepository, productoRepository, stockUbicacion);
    }

    @Mock private VentaRepository ventaRepository;
    @Mock private ClienteRepository clienteRepository;
    @Mock private ProductoRepository productoRepository;
    @Mock private VentaDetalleRepository ventaDetalleRepository;
    @Mock private SerieComprobanteRepository serieComprobanteRepository;
    @Mock private PromocionService promocionService;
    @Mock private MovimientoInventarioRepository movimientoInventarioRepository;
    @Mock private InventarioUbicacionRepository stockUbicacion;
    @Mock private MovimientoUbicacionRepository movimientosUbicacion;
    @InjectMocks private VentaService ventaService;

    @Test void rechazaSeriesDeBoletaSinRegistrarVentaNiDescontarStock() {
        Producto p=producto(1L,10,5.0);
        when(productoRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(p));
        SerieComprobante serie=new SerieComprobante();serie.setNombre("Boleta");serie.setActivo(true);
        when(serieComprobanteRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(serie));
        assertThrows(IllegalArgumentException.class,()->ventaService.registrarVentaCompleta(
            null,1L,"","","CONTADO",List.of(detalle(1L,1)),"NINGUNO",0.0));
        assertEquals(10,p.getStock());verifyNoInteractions(ventaRepository,ventaDetalleRepository);
    }

    @Test void aplicaPaqueteAunqueSeEnvieElMismoProductoEnDosLineas() {
        Producto p=producto(5L,10,12.0);p.setOfertaCantidad(3);p.setOfertaPrecio(32.0);
        when(productoRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(p));
        when(promocionService.precioPromocional(p)).thenReturn(12.0);
        SerieComprobante serie=new SerieComprobante();serie.setId(1L);serie.setNombre("Nota de Venta");serie.setCodigo("NV");serie.setActivo(true);
        when(serieComprobanteRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(serie));
        when(ventaRepository.save(any())).thenAnswer(i->i.getArgument(0));
        Venta venta=ventaService.registrarVentaCompleta(null,1L,"","","CONTADO",List.of(detalle(5L,1),detalle(5L,2)),"NINGUNO",0.0);
        assertEquals(32.0,venta.getTotal());assertEquals(36.0,venta.getSubtotal());assertEquals(4.0,venta.getDescuento());
        assertEquals(7,p.getStock());
        var captor=org.mockito.ArgumentCaptor.forClass(VentaDetalle.class);verify(ventaDetalleRepository).save(captor.capture());
        assertEquals(3,captor.getValue().getCantidad());assertEquals(36.0,captor.getValue().getSubtotal());
    }

    @Test
    void dosProductosDescuentanSoloSucursalYRegistranSaldos() {
        Producto a=producto(1L, 100, 4.0), b=producto(2L, 200, 7.0);
        CajaSesion caja=new CajaSesion();UbicacionInventario tienda=new UbicacionInventario();tienda.setId(9L);caja.setTienda(tienda);
        InventarioUbicacion ia=new InventarioUbicacion();ia.setProducto(a);ia.setUbicacion(tienda);ia.setStock(5);
        InventarioUbicacion ib=new InventarioUbicacion();ib.setProducto(b);ib.setUbicacion(tienda);ib.setStock(8);
        when(productoRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(a));
        when(productoRepository.findByIdForUpdate(2L)).thenReturn(Optional.of(b));
        when(stockUbicacion.bloquear(1L,9L)).thenReturn(Optional.of(ia));
        when(stockUbicacion.bloquear(2L,9L)).thenReturn(Optional.of(ib));
        SerieComprobante serie=new SerieComprobante();serie.setId(1L);serie.setActivo(true);serie.setNombre("Nota de Venta");serie.setCodigo("NV");
        when(serieComprobanteRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(serie));
        when(ventaRepository.save(any())).thenAnswer(i->i.getArgument(0));
        when(promocionService.precioPromocional(a)).thenReturn(4.0);when(promocionService.precioPromocional(b)).thenReturn(7.0);
        Venta venta=ventaService.registrarVentaCompleta(null,1L,"","CLIENTE","CONTADO",List.of(detalle(1L,2),detalle(2L,3)),"NINGUNO",0.0,caja);
        assertEquals(29.0,venta.getTotal());assertEquals(3,ia.getStock());assertEquals(5,ib.getStock());
        assertEquals(100,a.getStock());assertEquals(200,b.getStock());assertEquals(true,venta.getStockSucursal());
        var captor=org.mockito.ArgumentCaptor.forClass(MovimientoUbicacion.class);verify(movimientosUbicacion,times(2)).save(captor.capture());
        assertEquals(5,captor.getAllValues().get(0).getStockAnterior());assertEquals(3,captor.getAllValues().get(0).getStockPosterior());
        assertEquals(8,captor.getAllValues().get(1).getStockAnterior());assertEquals(5,captor.getAllValues().get(1).getStockPosterior());
        verify(ventaDetalleRepository,times(2)).save(any());verify(movimientoInventarioRepository,never()).save(any());
    }
    @Test
    void stockGeneralNoPermiteVenderSiSucursalNoTieneCantidad() {
        Producto a=producto(1L,100,4.0);InventarioUbicacion inv=new InventarioUbicacion();inv.setStock(1);
        CajaSesion caja=new CajaSesion();UbicacionInventario t=new UbicacionInventario();t.setId(9L);caja.setTienda(t);
        when(productoRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(a));when(stockUbicacion.bloquear(1L,9L)).thenReturn(Optional.of(inv));
        assertThrows(IllegalArgumentException.class,()->ventaService.registrarVentaCompleta(null,1L,"","","CONTADO",List.of(detalle(1L,2)),"NINGUNO",0.0,caja));
        verify(ventaRepository,never()).save(any());assertEquals(1,inv.getStock());assertEquals(100,a.getStock());
    }
    private Producto producto(Long id,int stock,double precio) {
        Producto p=new Producto();p.setId(id);p.setNombre("Producto "+id);p.setStock(stock);p.setEstado(1);p.setPrecio(precio);return p;
    }


    @Test
    void cantidadesDuplicadasSeAcumulanAntesDeValidarStock() {
        Producto producto = new Producto();
        producto.setId(1L);
        producto.setNombre("Linaza");
        producto.setEstado(1);
        producto.setStock(5);

        DetalleVentaDTO primero = detalle(1L, 3);
        DetalleVentaDTO segundo = detalle(1L, 3);
        org.mockito.Mockito.when(productoRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(producto));

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () ->
                ventaService.registrarVentaCompleta(null, 1L, "", "", "CONTADO",
                        List.of(primero, segundo), "NINGUNO", 0.0));

        assertEquals("Stock insuficiente para: Linaza. Disponible: 5, solicitado: 6", error.getMessage());
        verify(productoRepository).findByIdForUpdate(1L);
    }

    private DetalleVentaDTO detalle(Long productoId, Integer cantidad) {
        DetalleVentaDTO detalle = new DetalleVentaDTO();
        detalle.setProductoId(productoId);
        detalle.setCantidad(cantidad);
        return detalle;
    }
}
