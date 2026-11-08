package com.example.acceso.service;

import com.example.acceso.model.*;
import com.example.acceso.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PedidoMercadoPagoTest {
    PedidoRepository pedidos=mock(PedidoRepository.class);
    PedidoDetalleRepository detalles=mock(PedidoDetalleRepository.class);
    ProductoRepository productos=mock(ProductoRepository.class);
    VentaRepository ventas=mock(VentaRepository.class);
    VentaDetalleRepository ventaDetalles=mock(VentaDetalleRepository.class);
    SerieComprobanteRepository series=mock(SerieComprobanteRepository.class);
    PedidoService service=new PedidoService(pedidos,detalles,productos,ventas,ventaDetalles,series,
        mock(PromocionService.class),mock(CorreoService.class),mock(InventarioService.class));
    Pedido pedido;

    @BeforeEach void preparar() {
        pedido=new Pedido();pedido.setId(10L);pedido.setMetodoPago(MercadoPagoService.METODO);
        pedido.setEstado("PENDIENTE");pedido.setEstadoPago("VERIFICADO");
        pedido.setCliente(new Cliente());pedido.setSubtotal(20.0);pedido.setTotal(20.0);
        when(pedidos.bloquear(10L)).thenReturn(Optional.of(pedido));
    }

    @Test void guardaPedidoListoConPagoAprobado() {
        service.cambiarEstado(10L,"LISTO");
        assertEquals("LISTO",pedido.getEstado());verify(pedidos).save(pedido);
    }

    @Test void pedidoDelCatalogoAplicaOfertaYConservaCantidadFisica() {
        Producto p=new Producto();p.setId(5L);p.setNombre("Quinua");p.setEstado(1);p.setStock(10);p.setPrecio(12.0);
        p.setOfertaCantidad(3);p.setOfertaPrecio(32.0);
        when(productos.findByIdForUpdate(5L)).thenReturn(Optional.of(p));
        PromocionService promociones=(PromocionService)org.springframework.test.util.ReflectionTestUtils.getField(service,"promocionService");
        when(promociones.precioPromocional(p)).thenReturn(12.0);
        when(pedidos.save(any(Pedido.class))).thenAnswer(i->i.getArgument(0));
        Usuario usuario=new Usuario();usuario.setCliente(new Cliente());
        Pedido creado=service.crearPedido(usuario,Map.of(5L,3),"RECOJO",MercadoPagoService.METODO,null,null,null,null);
        assertEquals(32.0,creado.getTotal());assertEquals(36.0,creado.getSubtotal());
        assertEquals(3,creado.getDetalles().getFirst().getCantidad());assertEquals(32.0,creado.getDetalles().getFirst().getSubtotal());
        assertEquals(10,p.getStock());
    }

    @Test void admitePedidosAnterioresAprobados() {
        pedido.setMetodoPago("MERCADOPAGO_PRUEBA");pedido.setEstadoPago("PRUEBA_APROBADA");
        service.cambiarEstado(10L,"LISTO");assertEquals("LISTO",pedido.getEstado());
        assertEquals("Mercado Pago",pedido.getMetodoPagoNombre());assertEquals("VERIFICADO",pedido.getEstadoPagoNombre());
    }

    @Test void noEntregaPagosPendientesORechazados() {
        for(String estado:List.of("PENDIENTE","EN_PROCESO","RECHAZADO","REVISION")) {
            pedido.setEstadoPago(estado);
            assertThrows(IllegalArgumentException.class,()->service.cambiarEstado(10L,"ENTREGADO"));
        }
        verifyNoInteractions(ventas,productos,series);
    }

    @Test void entregarGeneraBoletaYDescuentaStockUnaSolaVez() {
        SerieComprobante serie=new SerieComprobante();serie.setId(1L);serie.setActivo(true);
        serie.setCodigo("NV");serie.setCorrelativoActual(0);
        when(series.findByNombreIgnoreCase("Nota de Venta")).thenReturn(Optional.of(serie));
        when(series.findByIdForUpdate(1L)).thenReturn(Optional.of(serie));
        when(ventas.save(any(Venta.class))).thenAnswer(i->i.getArgument(0));
        Producto producto=new Producto();producto.setId(5L);producto.setStock(10);
        PedidoDetalle detalle=new PedidoDetalle();detalle.setProducto(producto);detalle.setCantidad(2);
        detalle.setPrecioUnitario(10.0);detalle.setSubtotal(20.0);
        when(detalles.findByPedido(pedido)).thenReturn(List.of(detalle));
        when(productos.findByIdForUpdate(5L)).thenReturn(Optional.of(producto));
        service.cambiarEstado(10L,"ENTREGADO");
        assertEquals("ENTREGADO",pedido.getEstado());assertEquals(8,producto.getStock());
        assertNotNull(pedido.getVenta());assertEquals("MERCADOPAGO",pedido.getVenta().getMetodoPago());
        service.cambiarEstado(10L,"ENTREGADO");
        verify(ventas,times(1)).save(any(Venta.class));verify(productos,times(1)).save(producto);
        assertEquals(1,serie.getCorrelativoActual());
        verify(pedidos,times(2)).bloquear(10L);
        InventarioService inventario=(InventarioService)org.springframework.test.util.ReflectionTestUtils.getField(service,"inventarioService");
        verify(inventario,times(1)).sincronizarGeneral(producto);
    }
}
