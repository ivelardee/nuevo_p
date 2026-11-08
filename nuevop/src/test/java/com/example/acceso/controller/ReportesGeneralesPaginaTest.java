package com.example.acceso.controller;

import com.example.acceso.model.*;
import com.example.acceso.service.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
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
class ReportesGeneralesPaginaTest {
    @Autowired MockMvc mvc;
    @MockitoBean VentaService ventas;
    @MockitoBean ProductoService productos;
    @MockitoBean UsuarioService usuarios;
    @MockitoBean PedidoService pedidos;
    @MockitoBean CompraService compras;
    private Usuario admin, vendedor;
    private Producto miel, semillas;
    private Usuario usuario(Long id,String nombre,String perfilNombre) {
        var u=new Usuario();u.setId(id);u.setNombre(nombre);var p=new Perfil();p.setId(-1L);p.setNombre(perfilNombre);u.setPerfil(p);return u;
    }
    private Producto producto(Long id,String nombre) {
        var p=new Producto();p.setId(id);p.setNombre(nombre);p.setPrecio(40.0);return p;
    }
    private Venta venta(Long id,LocalDate fecha,Usuario vendedor,Producto producto,int cantidad,double total,double deuda,String cliente) {
        var v=new Venta();v.setId(id);v.setFecha(fecha);v.setHora("10:00");v.setEstado("COMPLETADA");v.setUsuario(vendedor);
        v.setNumeroDocumento("B001-"+id);v.setNombreCliente(cliente);v.setDocumentoCliente("12345678");v.setTotal(total);v.setSubtotal(total);v.setDescuento(0.0);v.setDeuda(deuda);v.setFormaPago(deuda>0?"CREDITO":"CONTADO");v.setMetodoPago("EFECTIVO");
        var d=new VentaDetalle();d.setVenta(v);d.setProducto(producto);d.setCantidad(cantidad);d.setPrecioUnitario(40.0);d.setSubtotal(total);v.setDetalles(List.of(d));return v;
    }
    @BeforeEach void datos() {
        admin=usuario(-10L,"Ana Pérez","administrador");vendedor=usuario(-20L,"Luis Gómez","vendedor");
        miel=producto(901L,"Miel natural");semillas=producto(902L,"Semillas de chía");
        var primera=venta(901L,LocalDate.of(2021,5,2),admin,miel,2,80.0,0.0,"Ana Pérez");
        var segunda=venta(902L,LocalDate.of(2021,5,15),vendedor,semillas,3,120.0,20.0,"José Núñez");
        var ambas=List.of(primera,segunda);
        when(ventas.listarVentas(any(),any())).thenAnswer(invocation -> {
            LocalDate desde=invocation.getArgument(0),hasta=invocation.getArgument(1);
            return ambas.stream().filter(v -> (desde==null || !v.getFecha().isBefore(desde)) && (hasta==null || !v.getFecha().isAfter(hasta))).toList();
        });
        when(ventas.obtenerDetallesParaReporte()).thenReturn(ambas.stream().flatMap(v -> v.getDetalles().stream()).toList());
        when(productos.listarTodos()).thenReturn(List.of(miel,semillas));when(productos.listarPorStockMinimo()).thenReturn(List.of());
        when(usuarios.listarUsuarios()).thenReturn(List.of(admin,vendedor));when(compras.listar()).thenReturn(List.of());
        var pedido=new Pedido();pedido.setVenta(segunda);when(pedidos.listarTodos()).thenReturn(List.of(pedido));
    }
    private MockHttpSession session(Usuario usuario,String opcion) {
        var session=new MockHttpSession();session.setAttribute("usuarioLogeado",usuario);
        var p=new Permiso();p.setOpcion(new Opcion(opcion));p.setPuedeVer(true);session.setAttribute("misPermisos",List.of(p));return session;
    }
    private String contenido(org.springframework.test.web.servlet.ResultActions result,String nombre) throws Exception {
        var response=result.andExpect(status().isOk()).andExpect(view().name("reportes")).andReturn().getResponse();
        String html=response.getContentAsString(StandardCharsets.UTF_8);assertTrue(html.contains("</html>"));
        Files.createDirectories(Path.of("target/ui-review"));Files.writeString(Path.of("target/ui-review/reportes-"+nombre+".html"),html);return html;
    }
    @Test void adminConsultaUnPeriodoHistoricoYVeLosDatosCorrectosEnGraficosYTablas() throws Exception {
        String html=contenido(mvc.perform(get("/reportes-spring").session(session(admin,"Historial de Ventas")).param("desde","2021-05-01").param("hasta","2021-05-31"))
            .andExpect(model().attribute("totalVentas",200.0)).andExpect(model().attribute("flujoCaja",180.0))
            .andExpect(model().attribute("totalPorCobrar",20.0)).andExpect(model().attribute("cantidadVentas",2))
            .andExpect(model().attribute("productosValoresGrafico",List.of(120.0,80.0))),"admin");
        assertTrue(html.contains("data-label=\"2021-05-02\" data-value=\"80.0\""));
        assertTrue(html.contains("data-label=\"2021-05-15\" data-value=\"120.0\""));
        assertTrue(html.contains("José Núñez"));assertTrue(html.contains("Reportes detallados"));
        assertTrue(html.contains("vista=detalle"));assertTrue(html.contains("name=\"usuarioId\""));
        assertTrue(html.contains("desde=2021-05-01&amp;hasta=2021-05-31"));
    }
    @Test void vendedorConservaSuAlcanceAunqueIntenteFiltrarPorOtroUsuario() throws Exception {
        String html=contenido(mvc.perform(get("/reportes-spring").session(session(vendedor,"Historial de Ventas")).param("usuarioId","-10"))
            .andExpect(model().attribute("totalVentas",120.0)),"vendedor");
        assertFalse(html.contains("name=\"usuarioId\""));assertTrue(html.contains("José Núñez"));assertFalse(html.contains("B001-901"));
    }
    @Test void inventarioAbreLaVistaDeMovimientosDelReporteDetallado() throws Exception {
        String html=contenido(mvc.perform(get("/reportes-spring").session(session(vendedor,"Gestión de Productos"))),"inventario");
        assertTrue(html.contains("vista=movimientos"));assertTrue(html.contains("Reportes detallados"));
    }
    @Test void filtrosSinDatosRenderizanTodosLosEstadosVacios() throws Exception {
        String html=contenido(mvc.perform(get("/reportes-spring").session(session(admin,"Historial de Ventas")).param("desde","2030-01-01").param("hasta","2030-01-31"))
            .andExpect(model().attribute("totalVentas",0.0)),"vacio");
        assertTrue(html.contains("No hay ventas con los filtros seleccionados."));assertFalse(html.contains("data-report-sale"));
    }
    @Test void visitantesNoAccedenAlReporte() throws Exception {
        mvc.perform(get("/reportes-spring").accept(org.springframework.http.MediaType.TEXT_HTML)).andExpect(redirectedUrl("/login"));
    }
}
