package com.example.acceso.service;
import com.example.acceso.model.*;
import com.example.acceso.repository.*;
import org.junit.jupiter.api.*;
import org.springframework.web.server.ResponseStatusException;
import java.math.*;
import java.time.*;
import java.util.*;
import java.io.*;
import java.util.zip.*;
import java.nio.charset.StandardCharsets;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class HistorialCajaServiceTest {
 CajaSesionRepository cajas=mock(CajaSesionRepository.class);VentaRepository ventas=mock(VentaRepository.class);VentaDetalleRepository detalles=mock(VentaDetalleRepository.class);MovimientoCajaRepository movimientos=mock(MovimientoCajaRepository.class);NotaCreditoRepository notas=mock(NotaCreditoRepository.class);
 HistorialCajaService servicio=new HistorialCajaService(cajas,ventas,detalles,movimientos,notas);
 Usuario admin;CajaSesion caja;Venta venta;
 @BeforeEach void preparar(){
  admin=new Usuario();admin.setId(1L);admin.setNombre("Admin");admin.setEsSuperAdmin(true);
  var tienda=new UbicacionInventario();tienda.setId(1L);tienda.setNombre("Tienda uno");
  caja=new CajaSesion();caja.setId(5L);caja.setTienda(tienda);caja.setOperador(admin);caja.setCajero(admin);caja.setAbierta(false);caja.setFecha(LocalDate.of(2026,11,7));caja.setTurno("AM");caja.setMontoInicial(new BigDecimal("20.00"));
  when(cajas.findById(5L)).thenReturn(Optional.of(caja));
  venta=new Venta();venta.setId(10L);venta.setNumeroDocumento("NV-0001");venta.setTotal(80.0);venta.setSubtotal(100.0);venta.setDescuento(20.0);venta.setEstado("COMPLETADA");venta.setCajaSesion(caja);
  new PagoPresencialService().aplicar(venta,List.of(new PagoPresencialService.Aporte("EFECTIVO",new BigDecimal("40"),new BigDecimal("50"),null),new PagoPresencialService.Aporte("YAPE",new BigDecimal("40"),null,"OP-1")));
  when(ventas.findByCajaSesionId(5L)).thenReturn(List.of(venta));
  when(detalles.findByVentaIdInOrderByVentaIdAscIdAsc(List.of(10L))).thenReturn(List.of(linea(1L,"Producto A",40),linea(2L,"Producto B",60)));
 }
 VentaDetalle linea(Long id,String nombre,double importe){Producto p=new Producto();p.setNombre(nombre);VentaDetalle d=new VentaDetalle();d.setId(id);d.setVenta(venta);d.setProducto(p);d.setCantidad(1);d.setPrecioUnitario(importe);d.setSubtotal(importe);return d;}
 @Test void descargaTodosLosProductosSinDuplicarTotalYConservaMixto()throws Exception{
  MovimientoCaja egreso=new MovimientoCaja();egreso.setTipo("EGRESO");egreso.setMonto(new BigDecimal("5.00"));egreso.setMotivo("Gasto de caja");when(movimientos.findByCajaIdOrderByFechaDesc(5L)).thenReturn(List.of(egreso));
  NotaCredito n=new NotaCredito();n.setNumero("BC-1");n.setVenta(venta);n.setTotal(10.0);when(notas.findByVentaIdInOrderByFechaAsc(List.of(10L))).thenReturn(List.of(n));
  var r=servicio.detalle(admin,5L);assertEquals(new BigDecimal("80.00"),r.totalVentas());assertEquals(new BigDecimal("70.00"),r.ventaNeta());assertEquals(1,r.ventas().size());assertEquals(2,r.productos().size());assertEquals(new BigDecimal("32.00"),r.productos().get(0).importe());assertEquals(new BigDecimal("48.00"),r.productos().get(1).importe());assertEquals(new BigDecimal("55.00"),r.efectivoCalculado());assertEquals(new BigDecimal("40.00"),r.porMedio().get("YAPE"));assertEquals(new BigDecimal("10.00"),r.pagos().get(0).vuelto());
  String xml="";try(var zip=new ZipInputStream(new ByteArrayInputStream(servicio.excel(r)))){ZipEntry e;while((e=zip.getNextEntry())!=null)if(e.getName().equals("xl/worksheets/sheet1.xml"))xml=new String(zip.readAllBytes(),StandardCharsets.UTF_8);}
  assertTrue(xml.contains("Producto A"));assertTrue(xml.contains("Producto B"));assertTrue(xml.contains("YAPE"));assertTrue(xml.contains("BC-1"));assertTrue(xml.contains("Gasto de caja"));
 }
 @Test void pdfIncluyeProductosPagosYTotalesYAdmiteVariasPaginas()throws Exception{
  var lineas=new ArrayList<VentaDetalle>();for(int i=0;i<100;i++)lineas.add(linea((long)i,"Producto PDF "+i,1));
  when(detalles.findByVentaIdInOrderByVentaIdAscIdAsc(List.of(10L))).thenReturn(lineas);
  byte[] bytes=com.example.acceso.util.HistorialCajaPdf.crear(servicio.detalle(admin,5L));
  try(var pdf=new com.itextpdf.kernel.pdf.PdfDocument(new com.itextpdf.kernel.pdf.PdfReader(new ByteArrayInputStream(bytes)))){
   assertTrue(pdf.getNumberOfPages()>1);StringBuilder texto=new StringBuilder();
   for(int i=1;i<=pdf.getNumberOfPages();i++)texto.append(com.itextpdf.kernel.pdf.canvas.parser.PdfTextExtractor.getTextFromPage(pdf.getPage(i)));
   for(String esperado:List.of("Caja #5","NV-0001","Producto PDF 99","YAPE","80.00","Sin registrar"))assertTrue(texto.toString().contains(esperado),esperado);
  }
 }
 @Test void ticketCajaConservaTotalesYFormatoTermico()throws Exception {
  byte[] bytes=com.example.acceso.util.HistorialCajaPdf.ticket(servicio.detalle(admin,5L));
  try(var pdf=new com.itextpdf.kernel.pdf.PdfDocument(new com.itextpdf.kernel.pdf.PdfReader(new ByteArrayInputStream(bytes)))) {
   StringBuilder texto=new StringBuilder();
   for(int i=1;i<=pdf.getNumberOfPages();i++) {
    assertEquals(com.example.acceso.util.TicketPdf.ANCHO,pdf.getPage(i).getPageSize().getWidth(),0.1);
    texto.append(com.itextpdf.kernel.pdf.canvas.parser.PdfTextExtractor.getTextFromPage(pdf.getPage(i)));
   }
   for(String esperado:List.of("Caja #5","NV-0001","Producto B","YAPE","Venta neta: S/ 80.00")) assertTrue(texto.toString().contains(esperado),esperado);
  }
 }
 @Test void cajaCerradaSinVentasSePuedeConsultarYExportar()throws Exception{when(ventas.findByCajaSesionId(5L)).thenReturn(List.of());var r=servicio.detalle(admin,5L);assertTrue(r.ventas().isEmpty());assertEquals(new BigDecimal("0.00"),r.totalVentas());assertNull(r.caja().contado());assertFalse(r.avisos().isEmpty());assertTrue(servicio.excel(r).length>0);
  try(var pdf=new com.itextpdf.kernel.pdf.PdfDocument(new com.itextpdf.kernel.pdf.PdfReader(new ByteArrayInputStream(com.example.acceso.util.HistorialCajaPdf.crear(r))))){assertTrue(com.itextpdf.kernel.pdf.canvas.parser.PdfTextExtractor.getTextFromPage(pdf.getPage(1)).contains("Sin registros."));}
 }
 @Test void pagoMixtoHistoricoSinDetalleNoSeInventaComoEfectivo(){venta.getPagos().clear();venta.setMetodoPago("MIXTO");var r=servicio.detalle(admin,5L);assertFalse(r.porMedio().containsKey("EFECTIVO"));assertTrue(r.avisos().stream().anyMatch(a->a.contains("sin desglose")));assertEquals(new BigDecimal("20.00"),r.efectivoCalculado());}
 @Test void sucursalNoPuedeDescargarCajaAjenaAunqueTengaPerfilAdmin(){Usuario usuario=new Usuario();usuario.setId(9L);usuario.setCuentaSucursal(true);Perfil p=new Perfil();p.setNombre("administrador");p.setEsSuperAdmin(true);usuario.setPerfil(p);var otra=new UbicacionInventario();otra.setId(2L);usuario.setUbicacionInventario(otra);var ex=assertThrows(ResponseStatusException.class,()->servicio.detalle(usuario,5L));assertEquals(403,ex.getStatusCode().value());verifyNoInteractions(ventas,detalles,movimientos,notas);}
}
