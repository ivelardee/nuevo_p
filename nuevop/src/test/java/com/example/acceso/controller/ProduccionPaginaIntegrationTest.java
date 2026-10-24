package com.example.acceso.controller;
import com.example.acceso.model.*;
import com.example.acceso.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.transaction.annotation.Transactional;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
@SpringBootTest(properties={"spring.jpa.hibernate.ddl-auto=none"})
@org.junit.jupiter.api.condition.EnabledIfSystemProperty(named="test.mysql", matches="true")
@AutoConfigureMockMvc
class ProduccionPaginaIntegrationTest {
 @Autowired MockMvc mvc;
 @Autowired UsuarioRepository usuarios;
 @Autowired org.springframework.transaction.support.TransactionTemplate tx;
 @Test void sinSesionRedirigeAlLogin() throws Exception {
  mvc.perform(get("/produccion")).andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/login"));
 }
 @Test void sinPermisoRedirigeAlInicio() throws Exception {
  MockHttpSession s=new MockHttpSession();s.setAttribute("usuarioLogeado",new Usuario());
  mvc.perform(get("/produccion").session(s)).andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/?error=sinPermiso"));
 }
 @Test void cargaPaginaCompletaConDatosReales() throws Exception {
  Usuario u=tx.execute(status -> { Usuario encontrado=usuarios.findAll().stream().filter(x->x.getPerfil()!=null && "administrador".equalsIgnoreCase(x.getPerfil().getNombre())).findFirst().orElseThrow(); encontrado.getPerfil().getPermisos().size();return encontrado; });
  MockHttpSession s=new MockHttpSession();s.setAttribute("usuarioLogeado",u);s.setAttribute("misPermisos",u.getPerfil().getPermisos());
  mvc.perform(get("/produccion").session(s)).andExpect(status().isOk()).andExpect(view().name("produccion"));
 }
}
