package com.example.acceso.controller;

import com.example.acceso.model.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties="spring.jpa.hibernate.ddl-auto=none")
@AutoConfigureMockMvc
class DashboardPaginaIntegrationTest {
    @Autowired MockMvc mvc;
    private MockHttpSession session(String perfil, boolean sucursal, List<Permiso> permisos) {
        Usuario user=new Usuario();user.setId(-1L);user.setNombre("Revisión de inicio");user.setCuentaSucursal(sucursal);
        Perfil role=new Perfil();role.setId(-1L);role.setNombre(perfil);user.setPerfil(role);
        var session=new MockHttpSession();session.setAttribute("usuarioLogeado",user);session.setAttribute("misPermisos",permisos);return session;
    }
    private Permiso permiso(String nombre, boolean ver) {
        var permiso=new Permiso();permiso.setOpcion(new Opcion(nombre));permiso.setPuedeVer(ver);return permiso;
    }
    private String render(String nombre, MockHttpSession session) throws Exception {
        var response=mvc.perform(get("/").session(session)).andExpect(status().isOk()).andExpect(view().name("index")).andReturn().getResponse();
        String html=response.getContentAsString(StandardCharsets.UTF_8);
        assertTrue(html.contains("homeWelcomeTitle"));assertTrue(html.contains("</html>"));
        Files.createDirectories(Path.of("target/ui-review"));Files.writeString(Path.of("target/ui-review/home-"+nombre+".html"),html);return html;
    }
    @Test void administradorVeResumenYAccesosSinNecesitarUnaListaExplicitaDePermisos() throws Exception {
        String html=render("admin",session("administrador",false,List.of()));
        String contenido=html.substring(html.indexOf("<section class=\"home-welcome\""));
        for(String route:List.of("/ventas/nueva","/productos/listar","/usuarios/listar","/pedidos","/configuracion/gestion")) assertTrue(contenido.contains("href=\""+route+"\""),route);
        assertTrue(contenido.contains("home-metrics"));
    }
    @Test void usuarioSoloVeLasTarjetasDeSusPermisosDeLectura() throws Exception {
        String html=render("limitado",session("vendedor",false,List.of(permiso("Gestión de Productos",true),permiso("Gestión de Usuarios",false),permiso("Nueva Venta",false))));
        String contenido=html.substring(html.indexOf("<section class=\"home-welcome\""));
        assertTrue(contenido.contains("href=\"/productos/listar\""));
        for(String route:List.of("/usuarios/listar","/ventas/nueva","/pedidos","/configuracion/gestion")) assertFalse(contenido.contains("href=\""+route+"\""),route);
    }
    @Test void usuarioSinPermisosTieneUnInicioUtilSinAccesosAdministrativos() throws Exception {
        String html=render("sin-permisos",session("vendedor",false,List.of()));
        String contenido=html.substring(html.indexOf("<section class=\"home-welcome\""));
        assertFalse(contenido.contains("home-metrics"));assertTrue(contenido.contains("home-empty-access"));
        assertFalse(contenido.contains("href=\"/usuarios/listar\""));
    }
    @Test void sucursalConservaElAccesoDirectoASuPuntoDeVenta() throws Exception {
        mvc.perform(get("/").session(session("sucursal",true,List.of())))
            .andExpect(redirectedUrl("/ventas/nueva"));
    }
    @Test void visitanteSigueAccediendoAlSitioPublico() throws Exception {
        mvc.perform(get("/")).andExpect(redirectedUrl("/inicio"));
    }
}
