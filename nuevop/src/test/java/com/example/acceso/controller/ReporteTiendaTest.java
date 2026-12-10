package com.example.acceso.controller;
import com.example.acceso.model.*;
import com.example.acceso.repository.*;
import com.example.acceso.service.ProduccionService;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import java.util.*;
import java.time.*;
import java.nio.file.*;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.ui.ExtendedModelMap;
import org.thymeleaf.spring6.SpringTemplateEngine;
import org.thymeleaf.context.Context;
class ReporteTiendaTest {
 @Test void devuelveResumenNetoConCajeroYVendedorSeparadosYRenderiza() throws Exception {
  ProductoRepository p=mock(ProductoRepository.class);VentaRepository v=mock(VentaRepository.class);CompraRepository c=mock(CompraRepository.class);InventarioUbicacionRepository i=mock(InventarioUbicacionRepository.class);NotaCreditoRepository n=mock(NotaCreditoRepository.class);ProduccionService s=mock(ProduccionService.class);
  Usuario admin=new Usuario();admin.setId(1L);admin.setNombre("Cajero");Perfil perfil=new Perfil();perfil.setNombre("administrador");perfil.setEsSuperAdmin(true);admin.setPerfil(perfil);
  Usuario vendedor=new Usuario();vendedor.setId(2L);vendedor.setNombre("Vendedora");
  UbicacionInventario tienda=new UbicacionInventario();tienda.setId(1L);tienda.setNombre("Musas");when(s.ubicaciones(admin)).thenReturn(List.of(tienda));
  CajaSesion caja=new CajaSesion();caja.setTienda(tienda);caja.setCajero(admin);caja.setTurno("AM");
  Producto producto=new Producto();producto.setId(1L);producto.setNombre("Cacao");when(p.findAll()).thenReturn(List.of(producto));
  Venta venta=new Venta();venta.setId(1L);venta.setCajaSesion(caja);venta.setVendedor(vendedor);venta.setTotal(100.0);venta.setEstado("AJUSTADA");venta.setDocumentoCliente("20123456789");venta.setFecha(LocalDate.of(2026,9,1));VentaDetalle d=new VentaDetalle();d.setProducto(producto);d.setCantidad(10);d.setPrecioUnitario(10.0);venta.setDetalles(List.of(d));
  NotaCredito nota=new NotaCredito();nota.setVenta(venta);nota.setTotal(20.0);NotaCreditoDetalle nd=new NotaCreditoDetalle();nd.setProducto(producto);nd.setCantidad(2);nd.setPrecioUnitario(10.0);nota.getDetalles().add(nd);when(n.findAll()).thenReturn(List.of(nota));
  when(v.findByFechaBetweenOrderByFechaDescHoraDescIdDesc(any(),any())).thenReturn(List.of(venta));
  when(v.findAll()).thenReturn(List.of(venta));
  producto.setUnidadMaster(12);InventarioUbicacion stock=new InventarioUbicacion();stock.setUbicacion(tienda);stock.setProducto(producto);stock.setStock(16);when(i.findByUbicacionIdOrderByProductoNombreAsc(1L)).thenReturn(List.of(stock));
  MovimientoUbicacion uso=new MovimientoUbicacion();uso.setProducto(producto);uso.setUbicacion(tienda);uso.setResponsableProduccion(vendedor);uso.setCantidad(3);when(s.consumos(eq(admin),any(),eq(1L))).thenReturn(List.of(uso));
  ReporteTiendaController controller=new ReporteTiendaController(p,v,c,i,n,s);MockHttpSession session=new MockHttpSession();session.setAttribute("usuarioLogeado",admin);ExtendedModelMap model=new ExtendedModelMap();controller.ver("2026-09",1L,"","",session,model);
  ReporteTiendaController.Reporte r=(ReporteTiendaController.Reporte)model.get("reporte");assertEquals(8,r.filas().getFirst().ventas());assertNull(r.filas().getFirst().costo());assertEquals(80,r.vendedores().getFirst().total());assertEquals("Vendedora",r.vendedores().getFirst().vendedor());assertEquals("Cajero",r.vendedores().getFirst().cajero());
  assertEquals(12,r.filas().getFirst().unidadMaster());assertEquals(3,r.filas().getFirst().usoProduccion());assertEquals(LocalDate.of(2026,9,1),r.filas().getFirst().ultimaVenta());assertEquals(80,r.filas().getFirst().importe());assertEquals(80,r.documentos().getFirst().total());assertEquals(1,r.documentos().getFirst().cantidad());
  assertTrue(controller.excel("2026-09",1L,"","",session).getBody().length>0);
  Compra antigua=new Compra();antigua.setId(1L);antigua.setFecha(LocalDateTime.of(2026,7,1,10,0));CompraDetalle ac=new CompraDetalle();ac.setProducto(producto);ac.setCostoUnitario(8.0);antigua.setDetalles(List.of(ac));
  Compra reciente=new Compra();reciente.setId(2L);reciente.setFecha(LocalDateTime.of(2026,8,10,10,0));CompraDetalle rc=new CompraDetalle();rc.setProducto(producto);rc.setCostoUnitario(0.0);reciente.setDetalles(List.of(rc));when(c.findAll()).thenReturn(List.of(reciente,antigua));
  controller.ver("2026-09",1L,"","",session,model);ReporteTiendaController.Reporte actualizado=(ReporteTiendaController.Reporte)model.get("reporte");assertEquals(0.0,actualizado.filas().getFirst().ultimoPrecio());assertEquals(LocalDate.of(2026,8,10),actualizado.filas().getFirst().ultimaCompra());
  String html=Files.readString(Path.of("src/main/resources/templates/reportes-tienda.html")).replaceAll("th:replace=\"[^\"]*\"", "");
  SpringTemplateEngine engine=new SpringTemplateEngine();Context context=new Context();context.setVariables(model);String rendered=engine.process(html,context);assertTrue(rendered.contains("Cacao"));assertTrue(rendered.contains("Vendedora"));assertFalse(rendered.contains("th:text"));
 }
 @Test void giroUsaDiasTranscurridosYMesCompleto() {
  LocalDate hoy=LocalDate.of(2026,9,7);
  assertEquals(7,ReporteTiendaController.diasBase(YearMonth.of(2026,9),hoy));assertEquals(31,ReporteTiendaController.diasBase(YearMonth.of(2026,8),hoy));assertEquals(0,ReporteTiendaController.diasBase(YearMonth.of(2026,10),hoy));
  assertEquals(14.0,ReporteTiendaController.giro(20,10,7));assertNull(ReporteTiendaController.giro(20,0,7));assertEquals(0.0,ReporteTiendaController.giro(0,10,7));
 }
 @Test void separaDocumentosSinConfundirComprobantes() {
  assertEquals("RUC",ReporteTiendaController.tipoDocumento("20123456789"));assertEquals("DNI",ReporteTiendaController.tipoDocumento("01234567"));assertEquals("SIN DOCUMENTO",ReporteTiendaController.tipoDocumento(null));assertEquals("OTRO",ReporteTiendaController.tipoDocumento("ABC12345"));
 }
}
