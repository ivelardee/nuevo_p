package com.example.acceso.controller;

import com.example.acceso.model.*;
import com.example.acceso.repository.*;
import com.example.acceso.service.ProduccionService;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.*;
import java.util.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties="spring.jpa.hibernate.ddl-auto=none")
@AutoConfigureMockMvc
class ReportesDetalladosPaginaTest {
    @Autowired MockMvc mvc;
    @MockitoBean VentaRepository ventas;
    @MockitoBean ProduccionService produccion;
    @MockitoBean MovimientoUbicacionRepository movimientos;
    @MockitoBean MovimientoInventarioRepository generales;
    private UbicacionInventario tienda;
    private Producto miel, semillas;
    @BeforeEach void datos() {
        tienda=new UbicacionInventario();tienda.setId(5L);tienda.setNombre("Sucursal Centro");tienda.setTipo(UbicacionInventario.Tipo.SUCURSAL);
        when(produccion.ubicaciones(any())).thenReturn(List.of(tienda));
        miel=producto(1L,"Miel natural");semillas=producto(2L,"Semillas de chía");
        var venta=new Venta();venta.setId(10L);venta.setEstado("COMPLETADA");venta.setTotal(27.0);venta.setFecha(LocalDate.of(2026,10,10));venta.setHora("10:00");venta.setNumeroDocumento("B001-0010");venta.setNombreCliente("José Núñez");venta.setTipoComprobante("BOLETA");
        var caja=new CajaSesion();caja.setTienda(tienda);caja.setTurno("Mañana");venta.setCajaSesion(caja);venta.setDetalles(List.of(detalle(miel,2,5.0),detalle(semillas,1,20.0)));
        when(ventas.findByFechaBetweenOrderByFechaDescHoraDescIdDesc(any(),any())).thenReturn(List.of(venta));
        var movimiento=new MovimientoUbicacion();movimiento.setUbicacion(tienda);movimiento.setProducto(miel);movimiento.setFecha(LocalDateTime.of(2026,10,15,9,30));movimiento.setTipo("ENTRADA");movimiento.setMotivo("COMPRA");movimiento.setCantidad(10);movimiento.setStockAnterior(5);movimiento.setStockPosterior(15);movimiento.setObservacion("Ingreso de José Núñez");
        when(movimientos.findByUbicacionIdOrderByFechaDesc(5L)).thenReturn(List.of(movimiento));
    }
    private Producto producto(Long id,String nombre) {var p=new Producto();p.setId(id);p.setNombre(nombre);p.setMarca("Natural Time");var c=new Categoria();c.setNombre("Naturales");p.setCategoria(c);return p;}
    private VentaDetalle detalle(Producto p,int cantidad,double precio) {var d=new VentaDetalle();d.setProducto(p);d.setCantidad(cantidad);d.setPrecioUnitario(precio);return d;}
    private MockHttpSession session(String rol,String permiso) {
        var u=new Usuario();u.setId(-1L);u.setNombre("Revisión de reportes");var p=new Perfil();p.setId(-1L);p.setNombre(rol);u.setPerfil(p);
        var session=new MockHttpSession();session.setAttribute("usuarioLogeado",u);var acceso=new Permiso();acceso.setOpcion(new Opcion(permiso));acceso.setPuedeVer(true);session.setAttribute("misPermisos",List.of(acceso));return session;
    }
    private String render(String vista,String nombre,MockHttpSession session,String marca) throws Exception {
        var response=mvc.perform(get("/ventas/reportes-detalle").session(session).param("vista",vista).param("desde","2026-10-01").param("hasta","2026-10-31").param("marca",marca))
            .andExpect(status().isOk()).andExpect(view().name("reporte-ventas-detalle")).andReturn().getResponse();
        String html=response.getContentAsString(StandardCharsets.UTF_8);assertTrue(html.contains("</html>"));
        Files.createDirectories(Path.of("target/ui-review"));Files.writeString(Path.of("target/ui-review/details-"+nombre+".html"),html);return html;
    }
    @Test void lasTresVistasConservanDatosYFormatos() throws Exception {
        var session=session("administrador","Historial de Ventas");
        for(String vista:List.of("detalle","acumulado","movimientos")) {
            String html=render(vista,vista,session,"");assertTrue(html.contains("Miel natural"));assertTrue(html.contains("data-detail-row"));assertTrue(html.contains("name=\"excel\""));
            if(!vista.equals("movimientos")) assertTrue(html.contains("Semillas de chía"));
            if(vista.equals("detalle")) {assertTrue(html.contains("José Núñez"));assertTrue(html.contains("10/10/2026"));assertTrue(html.contains("details-cell--number"));}
            if(vista.equals("movimientos")) assertTrue(html.contains("15/10/2026 09:30"));
        }
    }
    @Test void muestraSoloLasVistasPermitidas() throws Exception {
        String ventas=render("detalle","solo-ventas",session("vendedor","Historial de Ventas"),"");
        assertTrue(ventas.contains("value=\"acumulado\""));assertFalse(ventas.contains("value=\"movimientos\""));
        String inventario=render("movimientos","solo-inventario",session("almacenero","Gestión de Productos"),"");
        assertFalse(inventario.contains("value=\"detalle\""));assertFalse(inventario.contains("value=\"acumulado\""));assertTrue(inventario.contains("value=\"movimientos\""));
    }
    @Test void sinDatosConservaColumnasYEstadoVacio() throws Exception {
        String html=render("detalle","vacio",session("administrador","Historial de Ventas"),"Marca no existente");
        assertFalse(html.contains("data-detail-row"));assertTrue(html.contains("Sin registros para esta consulta"));assertTrue(html.contains("colspan=\"14\""));
    }
    @Test void exportaExcelSinCambiarLosDatosDelReporte() throws Exception {
        var response=mvc.perform(get("/ventas/reportes-detalle").session(session("administrador","Historial de Ventas")).param("vista","detalle").param("desde","2026-10-01").param("hasta","2026-10-31").param("excel","true"))
            .andExpect(status().isOk()).andExpect(header().string("Content-Type","application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")).andReturn().getResponse();
        byte[] bytes=response.getContentAsByteArray();assertTrue(bytes.length>100);
        Files.createDirectories(Path.of("target/ui-review"));Files.write(Path.of("target/ui-review/details-export.xlsx"),bytes);
    }
}
