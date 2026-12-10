package com.example.acceso.controller;
import com.example.acceso.model.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import java.util.*;
import java.math.BigDecimal;
class ReporteVentasTest {
 private Venta venta() {
  Venta v=new Venta();v.setEstado("COMPLETADA");v.setTotal(27.0);v.setNumeroDocumento("B001-1");v.setNombreCliente("Ana");v.setTipoComprobante("BOLETA");
  CajaSesion caja=new CajaSesion();UbicacionInventario tienda=new UbicacionInventario();tienda.setId(5L);tienda.setNombre("Tienda 1");caja.setTienda(tienda);caja.setTurno("AM");v.setCajaSesion(caja);
  v.setDetalles(List.of(detalle(1L,"Marca A",2,5.0),detalle(2L,"Marca B",1,20.0)));return v;
 }
 private VentaDetalle detalle(Long id,String marca,int cantidad,double precio) {
  Producto p=new Producto();p.setId(id);p.setNombre("Producto "+id);p.setMarca(marca);Categoria c=new Categoria();c.setNombre("Semillas");p.setCategoria(c);
  VentaDetalle d=new VentaDetalle();d.setProducto(p);d.setCantidad(cantidad);d.setPrecioUnitario(precio);return d;
 }
 @Test void separaDosProductosSinDuplicarTotalYDistribuyeDescuento() {
  var t=ReporteVentasController.ventas(List.of(venta()),Set.of(5L),"","",false);
  assertEquals(2,t.filas().size());assertEquals(new BigDecimal("27.00"),t.filas().get(0).get(3));assertNull(t.filas().get(1).get(3));
  assertEquals(new BigDecimal("9.00"),t.filas().get(0).get(12));assertEquals(new BigDecimal("18.00"),t.filas().get(1).get(12));
 }
 @Test void acumulaPorIdProductoYRespetaFiltros() {
  var t=ReporteVentasController.ventas(List.of(venta(),venta()),Set.of(5L),"Marca A","Semillas",true);
  assertEquals(1,t.filas().size());assertEquals(4L,t.filas().get(0).get(4));assertEquals(new BigDecimal("18.00"),t.filas().get(0).get(5));
  assertTrue(ReporteVentasController.ventas(List.of(venta()),Set.of(8L),"","",false).filas().isEmpty());
  assertTrue(ReporteVentasController.ventas(List.of(venta()),Set.of(5L),"","Otra",false).filas().isEmpty());
 }
 @Test void filtroSegundoProductoConservaTotalUnaVez() {
  var t=ReporteVentasController.ventas(List.of(venta()),Set.of(5L),"Marca B","",false);
  assertEquals(1,t.filas().size());assertEquals(new BigDecimal("27.00"),t.filas().get(0).get(3));
 }

 @Test void exportacionConservaDatosYHojaExcel() throws Exception {
  var t=ReporteVentasController.ventas(List.of(venta()),Set.of(5L),"","",false);
  byte[] x=com.example.acceso.util.ExcelSimple.crear(ReporteVentasController.exportar(t,java.time.LocalDate.of(2026,9,1),java.time.LocalDate.of(2026,9,25),"",""));
  try(var zip=new java.util.zip.ZipInputStream(new java.io.ByteArrayInputStream(x))) {
   String hoja="";java.util.zip.ZipEntry e;
   while((e=zip.getNextEntry())!=null)if(e.getName().equals("xl/worksheets/sheet1.xml"))hoja=new String(zip.readAllBytes(),java.nio.charset.StandardCharsets.UTF_8);
   assertTrue(hoja.contains("Producto 1"));assertTrue(hoja.contains("Producto 2"));assertTrue(hoja.contains("27.00"));assertTrue(hoja.contains("Ana"));
  }
 }
 @Test void plantillaRenderizaAmbosProductos() throws Exception {
  String html=java.nio.file.Files.readString(java.nio.file.Path.of("src/main/resources/templates/reporte-ventas-detalle.html"));
  html=html.replaceAll("<div th:replace=\"[^\"]*\"></div>","");
  html=html.replaceAll("<th:block th:replace=\"[^\"]*\"></th:block>","");
  var engine=new org.thymeleaf.spring6.SpringTemplateEngine();engine.setTemplateResolver(new org.thymeleaf.templateresolver.StringTemplateResolver());
  var context=new org.thymeleaf.context.Context();context.setVariable("tabla",ReporteVentasController.ventas(List.of(venta()),Set.of(5L),"","",false));
  context.setVariable("vista","detalle");context.setVariable("tiendas",List.of());context.setVariable("desde",java.time.LocalDate.now());context.setVariable("hasta",java.time.LocalDate.now());context.setVariable("marca","");context.setVariable("categoria","");
  String salida=engine.process(html,context);assertTrue(salida.contains("Producto 1"));assertTrue(salida.contains("Producto 2"));
 }
 @Test void rechazaSucursalAjenaYRangoInvalido() {
  var repo=org.mockito.Mockito.mock(com.example.acceso.repository.VentaRepository.class);
  var prod=org.mockito.Mockito.mock(com.example.acceso.service.ProduccionService.class);
  var ctl=new ReporteVentasController(repo,prod,org.mockito.Mockito.mock(com.example.acceso.repository.MovimientoUbicacionRepository.class),org.mockito.Mockito.mock(com.example.acceso.repository.MovimientoInventarioRepository.class));
  var sesion=new org.springframework.mock.web.MockHttpSession();Usuario u=new Usuario();Perfil perfil=new Perfil();perfil.setNombre("administrador");perfil.setEsSuperAdmin(true);u.setPerfil(perfil);sesion.setAttribute("usuarioLogeado",u);
  var model=new org.springframework.ui.ExtendedModelMap();
  var e=assertThrows(org.springframework.web.server.ResponseStatusException.class,()->ctl.ver(null,null,"","",99L,"detalle",true,sesion,model));assertEquals(403,e.getStatusCode().value());
  var hoy=java.time.LocalDate.now();e=assertThrows(org.springframework.web.server.ResponseStatusException.class,()->ctl.ver(hoy,hoy.minusDays(1),"","",null,"detalle",true,sesion,model));assertEquals(400,e.getStatusCode().value());
 }
}
