package com.example.acceso.service;
import com.example.acceso.dto.DetalleVentaDTO;
import com.example.acceso.model.*;
import com.example.acceso.repository.*;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import java.time.*;
import java.math.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
@DataJpaTest(showSql=false,properties={"spring.jpa.database-platform=org.hibernate.dialect.H2Dialect","spring.jpa.hibernate.ddl-auto=create-drop","app.lotes.enabled=true","app.mercadopago.enabled=true"})
@Import({ReembolsoService.class,com.fasterxml.jackson.databind.ObjectMapper.class,ReservaService.class,CajaService.class,ArqueoCajaService.class,AuditoriaService.class,PagoPresencialService.class,LoteService.class,InventarioService.class,UbicacionInventarioService.class,VentaService.class})
class OperacionPersistenciaTest {
 @Autowired ReservaService reservas;@Autowired ReservaStockRepository reservaRepo;
 @Autowired EntityManager em;@Autowired LoteService lotes;@Autowired CajaService cajas;@Autowired VentaService ventas;@Autowired PagoPresencialService pagos;@Autowired ArqueoCajaService arqueo;@Autowired UbicacionInventarioService ubicaciones;
 @Autowired VentaRepository ventaRepo;@Autowired LoteStockRepository loteRepo;@Autowired InventarioUbicacionRepository inventarios;@Autowired EventoAuditoriaRepository eventos;
 @MockitoBean PromocionService promociones;
 @MockitoBean MercadoPagoClient client;
 @Autowired ReembolsoService reembolsos;
 @Autowired com.fasterxml.jackson.databind.ObjectMapper json;
 record Datos(Usuario usuario,Producto producto,UbicacionInventario general,UbicacionInventario tienda,SerieComprobante serie){}
 Datos preparar(){
  UbicacionInventario g=new UbicacionInventario();g.setCodigo("ALG-001");g.setNombre("General");g.setTipo(UbicacionInventario.Tipo.ALMACEN_GENERAL);em.persist(g);
  UbicacionInventario t=new UbicacionInventario();t.setCodigo("STAND-03");t.setNombre("Stand 03");t.setTipo(UbicacionInventario.Tipo.SUCURSAL);em.persist(t);
  Usuario u=new Usuario();u.setNombre("Operador");u.setUsuario("operador");u.setClave("hash");u.setTrabajador(true);u.setUbicacionInventario(t);em.persist(u);
  Producto p=new Producto();p.setNombre("Quinua");p.setPrecio(10.0);p.setStock(0);p.setCategoria(null);p.setProveedor(null);em.persist(p);
  SerieComprobante serie=new SerieComprobante();serie.setNombre("Nota de Venta");serie.setCodigo("NV");serie.setActivo(true);serie.setCorrelativoActual(0);em.persist(serie);em.flush();
  when(promociones.precioPromocional(any())).thenReturn(10.0);return new Datos(u,p,g,t,serie);
 }
 @Test void ventaMixtaDescuentaLotesYArqueaSoloSuEfectivo(){
  Datos d=preparar();LocalDate hoy=LocalDate.now(ZoneId.of("America/Lima"));
  lotes.contar(d.usuario(),d.producto().getId(),d.tienda().getId(),"L1",hoy.plusDays(5),3,"Conteo inicial");
  lotes.contar(d.usuario(),d.producto().getId(),d.tienda().getId(),"L2",hoy.plusDays(10),7,"Conteo inicial");
  CajaSesion caja=cajas.abrir(d.usuario(),d.tienda().getId(),d.usuario().getId(),"AM",new BigDecimal("50.00"));
  Venta venta=ventas.registrarVentaCompleta(d.usuario(),d.serie().getId(),"","CLIENTE GENERAL","CONTADO",List.of(new DetalleVentaDTO(d.producto().getId(),5,null)),"NINGUNO",0.0,caja);
  pagos.aplicar(venta,List.of(new PagoPresencialService.Aporte("EFECTIVO",new BigDecimal("20"),new BigDecimal("30"),null),new PagoPresencialService.Aporte("YAPE",new BigDecimal("30"),null,"OP-1")));ventaRepo.saveAndFlush(venta);
  assertEquals(0,loteRepo.findByProductoIdAndUbicacionIdAndCodigo(d.producto().getId(),d.tienda().getId(),"L1").orElseThrow().getCantidad());
  assertEquals(5,loteRepo.findByProductoIdAndUbicacionIdAndCodigo(d.producto().getId(),d.tienda().getId(),"L2").orElseThrow().getCantidad());
  assertEquals(new BigDecimal("70.00"),arqueo.consultar(d.usuario(),caja.getId()).esperado());
  arqueo.cerrar(d.usuario(),caja.getId(),new BigDecimal("70"),null);em.flush();
  Long ventaId=venta.getId(),cajaId=caja.getId();em.clear();
  assertEquals(2,ventaRepo.findById(ventaId).orElseThrow().getPagos().size());
  assertEquals(new BigDecimal("0.00"),em.find(CajaSesion.class,cajaId).getDiferencia());assertTrue(eventos.count()>=3);
 }
 @Test void transferenciaConservaLoteYFechaYActualizaAmbosSaldos(){Datos d=preparar();LocalDate vencimiento=LocalDate.now(ZoneId.of("America/Lima")).plusDays(10);
  lotes.contar(d.usuario(),d.producto().getId(),d.general().getId(),"ORIGEN",vencimiento,10,"Conteo inicial");
  ubicaciones.transferir(d.general().getId(),d.tienda().getId(),d.producto().getId(),4,"Abastecimiento",d.usuario());em.flush();em.clear();
  assertEquals(6,em.find(Producto.class,d.producto().getId()).getStock());
  assertEquals(4,loteRepo.findByProductoIdAndUbicacionIdAndCodigo(d.producto().getId(),d.tienda().getId(),"ORIGEN").orElseThrow().getCantidad());
  assertEquals(vencimiento,loteRepo.findByProductoIdAndUbicacionIdAndCodigo(d.producto().getId(),d.tienda().getId(),"ORIGEN").orElseThrow().getVencimiento());
  assertEquals(4,inventarios.findByProductoIdAndUbicacionId(d.producto().getId(),d.tienda().getId()).orElseThrow().getStock());
 }

 Pedido pedido(Datos d,int cantidad,String documento){Cliente c=new Cliente();c.setNombre("Cliente reserva");c.setDocumento(documento);em.persist(c);Pedido pedido=new Pedido();pedido.setCliente(c);pedido.setTipoEntrega("RECOJO");PedidoDetalle detalle=new PedidoDetalle();detalle.setPedido(pedido);detalle.setProducto(d.producto());detalle.setCantidad(cantidad);detalle.setPrecioUnitario(10.0);detalle.setSubtotal(cantidad*10.0);pedido.getDetalles().add(detalle);em.persist(pedido);em.flush();return pedido;}
 @Test void reservaExpiraAntesDelPagoPeroSeRetieneDuranteLaConfirmacion(){Datos d=preparar();lotes.contar(d.usuario(),d.producto().getId(),d.general().getId(),"DISP",LocalDate.now().plusDays(20),10,"Conteo inicial");Pedido pedido=pedido(d,6,"RESERVA1");reservas.asegurar(pedido,false);assertEquals(4,reservas.disponible(d.producto()));ReservaStock r=reservaRepo.findAll().getFirst();r.hasta=Instant.now().minusSeconds(1);assertEquals(10,reservas.disponible(d.producto()));reservas.asegurar(pedido,true);r.hasta=Instant.now().minusSeconds(1);assertEquals(4,reservas.disponible(d.producto()));reservas.liberar(pedido);assertEquals(10,reservas.disponible(d.producto()));}
 @Test void segundoPedidoNoPuedeReservarUnidadesYaComprometidas(){Datos d=preparar();lotes.contar(d.usuario(),d.producto().getId(),d.general().getId(),"DISP",LocalDate.now().plusDays(20),10,"Conteo inicial");Pedido primero=pedido(d,6,"RESERVA1");Pedido segundo=pedido(d,5,"RESERVA2");reservas.asegurar(primero,true);assertThrows(IllegalArgumentException.class,()->reservas.asegurar(segundo,false));assertEquals(4,reservas.disponible(d.producto()));}

 PagoMercadoPago pagoReembolsable(Datos d) {Pedido pedido=pedido(d,1,"REEMBOLSO1");pedido.setEstadoPago("VERIFICADO");PagoMercadoPago pago=new PagoMercadoPago();pago.id="intento-refund";pago.pedido=pedido;pago.importe=new BigDecimal("10.00");pago.vendedorId="123";pago.ordenId="ORD1";pago.estado="APROBADO";em.persist(pago);em.flush();when(client.configurado()).thenReturn(true);return pago;}
 com.fasterxml.jackson.databind.JsonNode ordenReembolso()throws Exception {return json.readTree("""
 {"id":"ORD1","external_reference":"intento-refund","user_id":"123","country_code":"PER","currency":"PEN","live_mode":false,"total_amount":"10.00","transactions":{"payments":[{"id":"PAY1"}]}}
 """);}
 com.fasterxml.jackson.databind.JsonNode reembolsoConfirmado()throws Exception {return json.readTree("""
 {"id":"ORD1","status":"processed","status_detail":"refunded","transactions":{"refunds":[{"transaction_id":"PAY1","status":"processed","amount":"10.00"}]}}
 """);}
 @Test void reembolsoConfirmadoCancelaSinDuplicarSolicitud()throws Exception {Datos d=preparar();PagoMercadoPago pago=pagoReembolsable(d);when(client.consultar("ORD1")).thenReturn(ordenReembolso());when(client.reembolsar(eq("ORD1"),eq("intento-refund-refund"),anyString())).thenReturn(reembolsoConfirmado());reembolsos.solicitar(pago.pedido.getId(),d.usuario(),"Cliente cancela pedido");assertEquals("REEMBOLSADO",pago.estado);assertEquals("CANCELADO",pago.pedido.getEstado());reembolsos.solicitar(pago.pedido.getId(),d.usuario(),"Cliente cancela pedido");verify(client,times(1)).reembolsar(anyString(),anyString(),anyString());}
 @Test void respuestaInciertaConservaReembolsoPendienteYLaMismaClave()throws Exception {Datos d=preparar();PagoMercadoPago pago=pagoReembolsable(d);when(client.consultar("ORD1")).thenReturn(ordenReembolso());when(client.reembolsar(anyString(),anyString(),anyString())).thenThrow(new MercadoPagoClient.Fallo("timeout",false)).thenReturn(reembolsoConfirmado());reembolsos.solicitar(pago.pedido.getId(),d.usuario(),"Cliente cancela pedido");assertEquals("REEMBOLSO_EN_PROCESO",pago.estado);assertNotEquals("CANCELADO",pago.pedido.getEstado());pago.siguienteConsulta=Instant.now().minusSeconds(1);reembolsos.reanudar(pago.pedido.getId());assertEquals("REEMBOLSADO",pago.estado);verify(client,times(2)).reembolsar(eq("ORD1"),eq("intento-refund-refund"),anyString());}
}
