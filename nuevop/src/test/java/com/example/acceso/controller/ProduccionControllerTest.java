package com.example.acceso.controller;
import com.example.acceso.model.*;
import com.example.acceso.service.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.web.server.ResponseStatusException;
import org.thymeleaf.spring6.SpringTemplateEngine;
import org.thymeleaf.context.Context;
import java.util.*;
import java.nio.file.*;
import java.time.*;
class ProduccionControllerTest {
 @Test void requiereSesionYPermiso(){ProduccionController c=new ProduccionController(mock(ProduccionService.class),mock(ProductoService.class));assertEquals("redirect:/login",c.ver("2026-09",new MockHttpSession(),new ExtendedModelMap()));MockHttpSession session=new MockHttpSession();session.setAttribute("usuarioLogeado",new Usuario());assertEquals("redirect:/?error=sinPermiso",c.ver("2026-09",session,new ExtendedModelMap()));}
 @Test void renderizaConsumoYResponsable() throws Exception {
  ProduccionService service=mock(ProduccionService.class);ProductoService productos=mock(ProductoService.class);Usuario u=new Usuario();u.setId(1L);u.setNombre("Responsable");Perfil p=new Perfil();p.setNombre("administrador");p.setEsSuperAdmin(true);u.setPerfil(p);UbicacionInventario t=new UbicacionInventario();t.setId(1L);t.setNombre("General");u.setUbicacionInventario(t);Producto producto=new Producto();producto.setId(2L);producto.setNombre("Insumo");
  MovimientoUbicacion m=new MovimientoUbicacion();m.setProducto(producto);m.setUbicacion(t);m.setCantidad(3);m.setUsuario(u);m.setResponsableProduccion(u);
  when(service.ubicaciones(u)).thenReturn(List.of(t));when(service.responsables(u)).thenReturn(List.of(u));when(productos.listarActivos()).thenReturn(List.of(producto));when(service.consumos(u,YearMonth.of(2026,9),null)).thenReturn(List.of(m));
  MockHttpSession session=new MockHttpSession();session.setAttribute("usuarioLogeado",u);ExtendedModelMap model=new ExtendedModelMap();new ProduccionController(service,productos).ver("2026-09",session,model);
  String template=Files.readString(Path.of("src/main/resources/templates/produccion.html")).replaceAll("th:replace=\"[^\"]*\"","");Context context=new Context();context.setVariables(model);String html=new SpringTemplateEngine().process(template,context);assertTrue(html.contains("Responsable"));assertTrue(html.contains("Insumo"));assertFalse(html.contains("th:text"));
 }
}
