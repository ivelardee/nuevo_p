package com.example.acceso.controller;

import com.example.acceso.model.Perfil;
import com.example.acceso.model.Usuario;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import java.nio.file.Files;
import java.nio.file.Path;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(properties = "spring.jpa.hibernate.ddl-auto=none")
@AutoConfigureMockMvc
class ConfiguracionPaginaIntegrationTest {
 @org.junit.jupiter.api.io.TempDir static Path contenidoTemporal;
 @org.springframework.test.context.DynamicPropertySource
 static void propiedades(org.springframework.test.context.DynamicPropertyRegistry registry) {
  registry.add("file.home-dir", () -> contenidoTemporal.toString());
 }
 @Autowired MockMvc mvc;
 @Test void renderizaNavegacionYContenidoPublico() throws Exception {
  Usuario user=new Usuario();user.setId(-1L);user.setNombre("Revision");
  Perfil perfil=new Perfil();perfil.setNombre("administrador");perfil.setEsSuperAdmin(true);user.setPerfil(perfil);
  var session=new MockHttpSession();session.setAttribute("usuarioLogeado",user);
  var response=mvc.perform(get("/configuracion/gestion").session(session))
    .andExpect(status().isOk()).andReturn().getResponse();
  String html=response.getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
  assertTrue(html.contains("data-config-target=\"#contacto\""));
  assertTrue(html.contains("id=\"pagina-publica\""));
  assertTrue(html.contains("id=\"uploadForm\""));
  assertTrue(html.contains("name=\"texto.heroTitulo\""));
  assertTrue(html.contains("name=\"texto.tarjeta1Url\""));
  assertTrue(html.contains("id=\"publico-nombreEmpresa\""));
  for (String tab : java.util.List.of("marca", "contacto", "slides", "pagina-publica")) {
   String selected=mvc.perform(get("/configuracion/gestion").param("pestana",tab).session(session))
     .andExpect(status().isOk()).andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
   assertTrue(selected.contains("href=\"/configuracion/gestion?pestana="+tab+"\""));
   Files.writeString(Path.of("target/config-tab-"+tab+".html"),selected);
  }
  Files.createDirectories(Path.of("target/ui-review"));
  Files.writeString(Path.of("target/ui-review/configuracion-gestion.html"),html);
 }
 @Test void publicaTextosEscapadosYConservaElCatalogo() throws Exception {
  Usuario user=new Usuario();user.setNombre("Revision");Perfil perfil=new Perfil();perfil.setNombre("administrador");perfil.setEsSuperAdmin(true);user.setPerfil(perfil);
  var session=new MockHttpSession();session.setAttribute("usuarioLogeado",user);
  mvc.perform(get("/configuracion/gestion").session(session)).andExpect(status().isOk());
  mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/configuracion/inicio/textos").session(session)
    .param("_csrf",(String)session.getAttribute("appCsrf"))
    .param("token",(String)session.getAttribute("inicioToken")).param("texto.heroTitulo","<script>mi título</script>")
    .param("texto.navNosotros","Nuestra historia").param("texto.cierreBoton","Ir a la tienda"))
    .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl("/configuracion/gestion#pagina-publica"));
  String html=mvc.perform(get("/inicio")).andExpect(status().isOk()).andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
  assertTrue(html.contains("&lt;script&gt;mi título&lt;/script&gt;"));
  assertTrue(html.contains("Nuestra historia"));assertTrue(html.contains("Ir a la tienda"));
  assertTrue(html.contains("data-public-section=\"nosotros\""));
  String catalogo=mvc.perform(get("/catalogo")).andExpect(status().isOk()).andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
  assertTrue(catalogo.contains("data-public-section=\"catalogo\""));
  assertTrue(catalogo.contains("Nuestra historia"), "El catálogo debe conservar los nombres editados del menú");
 }
}
