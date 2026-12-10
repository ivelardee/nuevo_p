package com.example.acceso.controller;
import com.example.acceso.model.*;
import com.example.acceso.repository.*;
import com.example.acceso.service.ProduccionService;
import org.junit.jupiter.api.*;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.ui.ExtendedModelMap;
import java.time.*;
import java.util.*;
import java.math.BigDecimal;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
import static org.junit.jupiter.api.Assertions.*;
class ReporteTiendaLogicaTest {
 ProductoRepository productos=mock(ProductoRepository.class);VentaRepository ventas=mock(VentaRepository.class);CompraRepository compras=mock(CompraRepository.class);InventarioUbicacionRepository inventario=mock(InventarioUbicacionRepository.class);NotaCreditoRepository notas=mock(NotaCreditoRepository.class);ProduccionService produccion=mock(ProduccionService.class);
 ReporteTiendaController controller=new ReporteTiendaController(productos,ventas,compras,inventario,notas,produccion);
 Usuario admin;UbicacionInventario tienda;Producto p1,p2;MockHttpSession session;
 @BeforeEach void datos(){admin=new Usuario();admin.setId(1L);admin.setNombre("Admin");Perfil perfil=new Perfil();perfil.setNombre("administrador");perfil.setEsSuperAdmin(true);admin.setPerfil(perfil);session=new MockHttpSession();session.setAttribute("usuarioLogeado",admin);tienda=new UbicacionInventario();tienda.setId(1L);tienda.setNombre("Centro");tienda.setTipo(UbicacionInventario.Tipo.SUCURSAL);p1=producto(1L,"Cacao");p2=producto(2L,"Miel");when(productos.findAll()).thenReturn(List.of(p1,p2));when(produccion.ubicaciones(admin)).thenReturn(List.of(tienda));}
 Producto producto(Long id,String nombre){Producto p=new Producto();p.setId(id);p.setNombre(nombre);p.setMarca("Natural Time");return p;}
 VentaDetalle detalle(Producto p,int cantidad,double precio){var d=new VentaDetalle();d.setProducto(p);d.setCantidad(cantidad);d.setPrecioUnitario(precio);return d;}
 Venta venta(double total,List<VentaDetalle> detalles){var v=new Venta();v.setId(1L);v.setEstado("COMPLETADA");v.setTotal(total);v.setFecha(LocalDate.of(2026,9,1));v.setDocumentoCliente("12345678");v.setDetalles(detalles);var caja=new CajaSesion();caja.setTienda(tienda);v.setCajaSesion(caja);when(ventas.findByFechaBetweenOrderByFechaDescHoraDescIdDesc(any(),any())).thenReturn(List.of(v));when(ventas.findAll()).thenReturn(List.of(v));return v;}
 ReporteTiendaController.Reporte reporte(Long tiendaId,String proveedor,String marca){var model=new ExtendedModelMap();controller.ver("2026-09",tiendaId,proveedor,marca,session,model);return (ReporteTiendaController.Reporte)model.get("reporte");}
 @Test void stockGeneralNoDependeDeUnaFilaAuxiliarYNoSeDuplica(){tienda.setTipo(UbicacionInventario.Tipo.ALMACEN_GENERAL);p1.setStock(12);var sucursal=new UbicacionInventario();sucursal.setId(2L);sucursal.setNombre("Sucursal");sucursal.setTipo(UbicacionInventario.Tipo.SUCURSAL);when(produccion.ubicaciones(admin)).thenReturn(List.of(tienda,sucursal));var i=new InventarioUbicacion();i.setProducto(p1);i.setUbicacion(sucursal);i.setStock(3);when(inventario.findByUbicacionIdOrderByProductoNombreAsc(2L)).thenReturn(List.of(i));assertEquals(12,reporte(1L,"","").filas().getFirst().stock());assertEquals(15,reporte(null,"","").filas().getFirst().stock());assertEquals(3,reporte(2L,"","").filas().getFirst().stock());}
 @Test void datosSinCajeroYComprasSinFechaNoInterrumpenElReporte(){venta(20,List.of(detalle(p1,2,10)));var compra=new Compra();compra.setFecha(null);when(compras.findAll()).thenReturn(List.of(compra));assertEquals("Sin cajero registrado",reporte(null,"","").vendedores().getFirst().cajero());}
 @Test void repartoConservaHastaElUltimoCentimo(){Producto p3=producto(3L,"Semillas");when(productos.findAll()).thenReturn(List.of(p1,p2,p3));venta(0.05,List.of(detalle(p1,1,1),detalle(p2,1,1),detalle(p3,1,1)));var r=reporte(null,"","");assertEquals(new BigDecimal("0.05"),r.filas().stream().map(f->BigDecimal.valueOf(f.importe())).reduce(BigDecimal.ZERO,BigDecimal::add));assertEquals(0.05,r.documentos().stream().mapToDouble(ReporteTiendaController.Documento::total).sum());}
 @Test void devolucionParcialNoOcultaAjustesNiDescuadraElNeto(){var v=venta(80,List.of(detalle(p1,5,10),detalle(p2,5,10)));v.setEstado("AJUSTADA");var n=new NotaCredito();n.setVenta(v);n.setTotal(50.0);var d=new NotaCreditoDetalle();d.setProducto(p1);d.setCantidad(5);d.setPrecioUnitario(10.0);n.getDetalles().add(d);when(notas.findAll()).thenReturn(List.of(n));var r=reporte(null,"","");assertEquals(30,r.filas().stream().mapToDouble(ReporteTiendaController.Fila::importe).sum());assertEquals(30,r.vendedores().getFirst().total());assertEquals(-10,r.filas().getFirst().importe());assertEquals(0,r.filas().getFirst().ventas());}
 @Test void reversionCompletaInclusoConDescuentoQuedaEnCero(){var v=venta(80,List.of(detalle(p1,10,10)));v.setEstado("REVERSADA");var r=reporte(null,"","");assertEquals(0,r.filas().stream().mapToDouble(ReporteTiendaController.Fila::importe).sum());assertEquals(0,r.filas().getFirst().ventas());assertNull(r.filas().getFirst().ultimaVenta());assertEquals(0,r.vendedores().getFirst().total());}
 @Test void costosInvalidosNoSePresentanComoCostosReales(){p1.setCostoFicha(Double.NaN);p2.setCostoFicha(-5.0);var r=reporte(null,"","");assertEquals(2,r.sinCosto());assertTrue(r.filas().stream().allMatch(f->f.costo()==null));assertNull(ReporteTiendaController.giro(-1,2,30));}
 @Test void conservaVentasAntiguasSinDetalle(){var v=venta(17.5,List.of());v.setProducto(p1);v.setCantidad(2);v.setPrecioVenta(8.75);var r=reporte(null,"","");assertEquals(17.5,r.filas().getFirst().importe());assertEquals(2,r.filas().getFirst().ventas());}
 @Test void normalizaFiltrosSinAplicarlosAlResumenGeneral(){venta(20,List.of(detalle(p1,2,10)));var proveedor=new Proveedor();proveedor.setRazonSocial("Proveedor Andino");p1.setProveedor(proveedor);var r=reporte(null," andino "," natural time ");assertEquals(1,r.filas().size());assertEquals(20,r.vendedores().getFirst().total());}
 @Test void ubicacionesNoPermitidasNoExponenDatos(){when(produccion.ubicaciones(admin)).thenReturn(List.of());assertTrue(reporte(null,"","").filas().isEmpty());var error=assertThrows(org.springframework.web.server.ResponseStatusException.class,()->reporte(99L,"",""));assertEquals(403,error.getStatusCode().value());}
}
