package com.example.acceso;
import com.example.acceso.model.*;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import java.nio.file.*;
import java.util.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.junit.jupiter.api.Assertions.*;
@SpringBootTest @AutoConfigureMockMvc
class ModuleDesignReviewTest {
 @Autowired MockMvc mvc;
 @Test void renderModules() throws Exception {
  Usuario user=new Usuario();user.setId(-1L);user.setNombre("Revisión visual");
  Perfil perfil=new Perfil();perfil.setId(-1L);perfil.setNombre("administrador");perfil.setEsSuperAdmin(true);user.setPerfil(perfil);
  var session=new MockHttpSession();session.setAttribute("usuarioLogeado",user);
  List<Permiso> permisos=new ArrayList<>();
  for(String name: List.of("Gestión de Productos","Gestión de Categorías","Gestión de Clientes","Gestión de Usuarios","Gestión de Perfiles","Gestion de Proveedores","Pedidos","Verificacion de Pagos","Descuentos y Promociones","Gestión Slider y Logo","Historial de Ventas")) {
   Permiso p=new Permiso();p.setOpcion(new Opcion(name));p.setPuedeVer(true);p.setPuedeCrear(true);p.setPuedeEditar(true);p.setPuedeEliminar(true);permisos.add(p);
  }
  session.setAttribute("misPermisos",permisos);
  Path out=Path.of("target/ui-review");Files.createDirectories(out);
  for(String route:List.of("/","/clientes/listar","/productos/listar","/categorias/listar","/usuarios/listar","/perfiles/listar","/trabajadores","/proveedores","/pedidos","/promociones","/ubicaciones","/produccion","/reportes-spring","/ventas/listar","/ventas/nueva","/configuracion/gestion","/verificacion-pagos")) {
   var response=mvc.perform(get(route).session(session)).andReturn().getResponse();
   String html=response.getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
   assertEquals(200,response.getStatus(),route);assertTrue(html.contains("admin-design.css"),route+" no renderizó el módulo");
   Files.writeString(out.resolve(route.equals("/")?"dashboard.html":route.substring(1).replace('/','-')+".html"),html);
  }
 }
}
