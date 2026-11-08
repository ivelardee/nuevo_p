package com.example.acceso.service;

import com.example.acceso.model.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.persistence.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.SimpleTransactionStatus;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.stream.Stream;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class MercadoPagoServiceTest {
    final ObjectMapper json = new ObjectMapper();
    PagoMercadoPago pago;
    Usuario usuario;

    @BeforeEach void preparar() {
        Cliente cliente = new Cliente(); cliente.setId(7L);
        usuario = new Usuario(); usuario.setCliente(cliente);
        Pedido pedido = new Pedido(); pedido.setId(10L); pedido.setCliente(cliente);
        pedido.setMetodoPago(MercadoPagoService.METODO); pedido.setEstado(PedidoService.ESTADO_PENDIENTE);
        pago = new PagoMercadoPago(); pago.id="intento-1"; pago.pedido=pedido;
        pago.importe=new BigDecimal("35.50"); pago.vendedorId="123"; pago.estado="EN_PROCESO";
        pago.solicitud="{\"token\":\"token-de-prueba\"}";
    }

    ObjectNode respuesta(String estado, String detalle) {
        return json.createObjectNode().put("id","ORD123").put("external_reference",pago.id)
            .put("user_id","123").put("country_code","PER").put("currency","PEN")
            .put("live_mode",false).put("total_amount","35.50").put("total_paid_amount","35.50")
            .put("status",estado).put("status_detail",detalle);
    }

    @Test void aprobacionNoConvierteLaPruebaEnVenta() {
        MercadoPagoService.aplicar(pago,respuesta("processed","accredited"));
        assertEquals("APROBADO",pago.estado);
        assertEquals("VERIFICADO",pago.pedido.getEstadoPago());
        assertEquals(PedidoService.ESTADO_PENDIENTE,pago.pedido.getEstado());
        assertNull(pago.solicitud);
        assertEquals("ORD123",pago.ordenId);
    }

    @Test void rechazaRespuestasQueNoCorrespondenAlIntento() {
        for(String campo:new String[]{"external_reference","user_id","country_code","currency","total_amount"}) {
            preparar(); ObjectNode r=respuesta("processed","accredited"); r.put(campo,"incorrecto");
            MercadoPagoService.aplicar(pago,r);
            assertEquals("REVISION",pago.estado,campo);
            assertNull(pago.pedido.getCodigoOperacion()); assertNull(pago.solicitud);
        }
    }

    @Test void bloqueaRespuestaRealYOrdenDistinta() {
        MercadoPagoService.aplicar(pago,respuesta("processed","accredited").put("live_mode",true));
        assertEquals("REVISION",pago.estado);
        preparar(); pago.ordenId="OTRA";
        MercadoPagoService.aplicar(pago,respuesta("processed","accredited"));
        assertEquals("REVISION",pago.estado);
    }

    @Test void noApruebaPagoParcialNiPedidoCancelado() {
        MercadoPagoService.aplicar(pago,respuesta("processed","accredited").put("total_paid_amount","1.00"));
        assertEquals("REVISION",pago.estado);
        preparar(); pago.pedido.setEstado(PedidoService.ESTADO_CANCELADO);
        MercadoPagoService.aplicar(pago,respuesta("processed","accredited"));
        assertEquals("REVISION",pago.estado);
    }

    @Test void rechazoLimpiaTokenYPendienteConservaOrdenParaConsultar() {
        MercadoPagoService.aplicar(pago,respuesta("failed","rejected"));
        assertEquals("RECHAZADO",pago.estado); assertNull(pago.solicitud);
        preparar(); MercadoPagoService.aplicar(pago,respuesta("processing","pending"));
        assertEquals("EN_PROCESO",pago.estado); assertEquals("ORD123",pago.ordenId); assertNull(pago.solicitud);
    }

    @Test void clienteAjenoNoPuedeAcceder() {
        Usuario otro=new Usuario(); Cliente cliente=new Cliente(); cliente.setId(8L); otro.setCliente(cliente);
        assertThrows(ResponseStatusException.class,()->MercadoPagoService.validarPropietario(pago.pedido,otro));
        assertThrows(ResponseStatusException.class,()->MercadoPagoService.validarPropietario(pago.pedido,null));
        assertDoesNotThrow(()->MercadoPagoService.validarPropietario(pago.pedido,usuario));
    }

    @Test void recuperaMismoIntentoTrasRespuestaInciertaYRespetaEspera() {
        MercadoPagoClient client=mock(MercadoPagoClient.class); when(client.configurado()).thenReturn(true);
        PlatformTransactionManager manager=mock(PlatformTransactionManager.class);
        when(manager.getTransaction(any())).thenAnswer(i->new SimpleTransactionStatus());
        EntityManager em=mock(EntityManager.class);
        @SuppressWarnings("unchecked") TypedQuery<PagoMercadoPago> query=mock(TypedQuery.class);
        when(em.find(Pedido.class,10L,LockModeType.PESSIMISTIC_WRITE)).thenReturn(pago.pedido);
        when(em.find(PagoMercadoPago.class,pago.id)).thenReturn(pago);
        when(em.createQuery(anyString(),eq(PagoMercadoPago.class))).thenReturn(query);
        when(query.setParameter(eq("id"),eq(10L))).thenReturn(query);
        when(query.setMaxResults(1)).thenReturn(query);
        when(query.getResultStream()).thenAnswer(i->Stream.of(pago));
        MercadoPagoService service=new MercadoPagoService(client,manager,json,true,"public-key");
        ReflectionTestUtils.setField(service,"em",em);
        String solicitud=pago.solicitud;
        when(client.crear(pago.id,solicitud)).thenThrow(new MercadoPagoClient.Fallo("timeout",false))
            .thenReturn(respuesta("processed","accredited"));
        service.actualizar(10L,usuario);
        assertEquals("EN_PROCESO",pago.estado); assertEquals(solicitud,pago.solicitud);
        service.actualizar(10L,usuario);
        verify(client,times(1)).crear(pago.id,solicitud);
        pago.siguienteConsulta=Instant.now().minusSeconds(1);
        // El siguiente ciclo del servidor recupera el pago sin sesión de navegador.
        @SuppressWarnings("unchecked") TypedQuery<Long> pendientes=mock(TypedQuery.class);
        when(em.createQuery(anyString(),eq(Long.class))).thenReturn(pendientes);
        when(pendientes.setParameter(eq("ahora"),any())).thenReturn(pendientes);
        when(pendientes.setMaxResults(20)).thenReturn(pendientes);
        when(pendientes.getResultList()).thenReturn(java.util.List.of(10L));
        service.reconciliarPendientes();
        verify(client,times(2)).crear(pago.id,solicitud);
        assertEquals("APROBADO",pago.estado); assertNull(pago.solicitud);
    }

    @Test void opcionDisponibleSoloConAmbasCredenciales() {
        MercadoPagoClient client=mock(MercadoPagoClient.class);
        MercadoPagoService service=new MercadoPagoService(client,mock(PlatformTransactionManager.class),json,true,"public-key");
        assertFalse(service.habilitado());
        when(client.configurado()).thenReturn(true); assertTrue(service.habilitado());
    }

    @Test void resumenConservaDetalleYPreciosDelPedidoAlRetomarPago() {
        PlatformTransactionManager manager=mock(PlatformTransactionManager.class);
        when(manager.getTransaction(any())).thenAnswer(i->new SimpleTransactionStatus());
        EntityManager em=mock(EntityManager.class);
        when(em.find(Pedido.class,10L,LockModeType.PESSIMISTIC_WRITE)).thenReturn(pago.pedido);
        MercadoPagoService service=new MercadoPagoService(mock(MercadoPagoClient.class),manager,json,true,"key");
        ReflectionTestUtils.setField(service,"em",em);
        Producto producto=new Producto();producto.setNombre("Quinua");producto.setPrecio(99.0);
        PedidoDetalle detalle=new PedidoDetalle();detalle.setProducto(producto);detalle.setCantidad(2);
        detalle.setPrecioUnitario(17.75);detalle.setSubtotal(35.5);
        pago.pedido.setDetalles(java.util.List.of(detalle));pago.pedido.setTotal(35.5);
        pago.pedido.setTipoEntrega("DELIVERY");pago.pedido.setDireccionEntrega("Av. Primavera 123");
        var resumen=service.resumenPedido(10L,usuario);
        assertEquals(2,resumen.get("carritoCantidad"));assertEquals(35.5,resumen.get("total"));
        assertEquals("Av. Primavera 123",resumen.get("direccionEntrega"));
        var items=(java.util.List<?>)resumen.get("carrito");
        assertEquals(17.75,((java.util.Map<?,?>)items.getFirst()).get("precio"));
        assertEquals("Quinua",((java.util.Map<?,?>)items.getFirst()).get("nombre"));
    }
    @Test void produccionSoloAceptaRespuestasDelMismoAmbiente() {
        pago.produccion=true;
        MercadoPagoService.aplicar(pago,respuesta("processed","accredited"));
        assertEquals("REVISION",pago.estado);
    }
    @Test void produccionAceptaPagoRealValidado() {
        pago.produccion=true;
        MercadoPagoService.aplicar(pago,respuesta("processed","accredited").put("live_mode",true));
        assertEquals("APROBADO",pago.estado);
    }
}
