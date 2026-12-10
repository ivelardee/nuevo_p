package com.example.acceso.controller;
import com.example.acceso.service.*;
import com.example.acceso.model.*;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
class InicioControllerTest {
 @Test void portadaConsultaLosMismosSlidesYMarcaQueCatalogo() throws Exception {
  var content=mock(ContenidoInicioService.class); var marca=mock(LogoConfigService.class); var slides=mock(SliderService.class);
  var config=new LogoConfig(); config.setRutaLogoCatalogo("/imagenes/logo/publico.png");
  var campaign=new Slider();campaign.setRutaImagen("/imagenes/slider/campania.png");
  when(content.leer()).thenReturn(new ContenidoInicioService.Contenido("Empresa", java.util.List.of()));
  when(marca.obtenerConfig()).thenReturn(config);when(slides.listarActivos()).thenReturn(java.util.List.of(campaign));
  var model=new org.springframework.ui.ExtendedModelMap();
  assert new InicioController(content,marca,slides).inicio(model,new MockHttpSession()).equals("inicio");
  org.junit.jupiter.api.Assertions.assertSame(config,model.get("logoConfig"));
  org.junit.jupiter.api.Assertions.assertEquals(java.util.List.of(campaign),model.get("sliders"));
 }
 @Test void visitanteNoPuedePublicar() throws Exception {
  var service=mock(ContenidoInicioService.class);
  var mvc=MockMvcBuilders.standaloneSetup(new InicioController(service,mock(LogoConfigService.class),mock(SliderService.class))).build();
  mvc.perform(get("/configuracion/inicio")).andExpect(status().isForbidden());
  mvc.perform(post("/configuracion/inicio/empresa").param("token","falso").param("empresa","alterado")).andExpect(status().isForbidden());
  verifyNoInteractions(service);
 }
 @Test void administradorNecesitaTokenValido() throws Exception {
  var service=mock(ContenidoInicioService.class);
  var mvc=MockMvcBuilders.standaloneSetup(new InicioController(service,mock(LogoConfigService.class),mock(SliderService.class))).build();
  var session=new MockHttpSession(); var u=mock(Usuario.class); var perfil=mock(Perfil.class);
  when(u.getPerfil()).thenReturn(perfil); when(perfil.getNombre()).thenReturn("administrador");when(perfil.getEsSuperAdmin()).thenReturn(true);
  session.setAttribute("usuarioLogeado",u);session.setAttribute("inicioToken","token-real");
  mvc.perform(post("/configuracion/inicio/empresa").session(session).param("token","otro")).andExpect(status().isForbidden());
  verifyNoInteractions(service);
  mvc.perform(post("/configuracion/inicio/empresa").session(session).param("token","token-real").param("empresa","Nuestra empresa")).andExpect(redirectedUrl("/configuracion/gestion#pagina-publica"));
  verify(service).empresa("Nuestra empresa");
  mvc.perform(get("/configuracion/inicio").session(session)).andExpect(redirectedUrl("/configuracion/gestion#pagina-publica"));
 }
 @Test void imagenDelNegocioCargaContenidoYToken() throws Exception {
  var service=mock(ContenidoInicioService.class);
  var controller=new ConfiguracionController();
  var sliders=mock(SliderService.class); var marca=mock(LogoConfigService.class);
  org.springframework.test.util.ReflectionTestUtils.setField(controller,"contenidoInicioService",service);
  org.springframework.test.util.ReflectionTestUtils.setField(controller,"sliderService",sliders);
  org.springframework.test.util.ReflectionTestUtils.setField(controller,"logoConfigService",marca);
  when(marca.obtenerConfig()).thenReturn(new LogoConfig());
  var session=new MockHttpSession(); var u=mock(Usuario.class); var perfil=mock(Perfil.class);
  when(u.getPerfil()).thenReturn(perfil); when(perfil.getNombre()).thenReturn("administrador");when(perfil.getEsSuperAdmin()).thenReturn(true);
  session.setAttribute("usuarioLogeado",u);
  var model=new org.springframework.ui.ExtendedModelMap();
  org.junit.jupiter.api.Assertions.assertEquals("configuracion",controller.gestion(session,model));
  verify(service).leer();
  org.junit.jupiter.api.Assertions.assertTrue(model.containsAttribute("contenido"));
  org.junit.jupiter.api.Assertions.assertNotNull(session.getAttribute("inicioToken"));
  var token=session.getAttribute("inicioToken");
  controller.gestion(session,model);
  org.junit.jupiter.api.Assertions.assertEquals(token,session.getAttribute("inicioToken"));
 }
 @Test void textosRequierenPermisoYTokenYConservanSoloCamposDeContenido() throws Exception {
  var service=mock(ContenidoInicioService.class);
  var mvc=MockMvcBuilders.standaloneSetup(new InicioController(service,mock(LogoConfigService.class),mock(SliderService.class))).build();
  mvc.perform(post("/configuracion/inicio/textos").param("token","x").param("texto.heroTitulo","Otro título")).andExpect(status().isForbidden());
  var session=new MockHttpSession(); var u=mock(Usuario.class); var perfil=mock(Perfil.class);
  when(u.getPerfil()).thenReturn(perfil);when(perfil.getNombre()).thenReturn("administrador");when(perfil.getEsSuperAdmin()).thenReturn(true);
  session.setAttribute("usuarioLogeado",u);session.setAttribute("inicioToken","real");
  mvc.perform(post("/configuracion/inicio/textos").session(session).param("token","otro").param("texto.heroTitulo","Otro título")).andExpect(status().isForbidden());
  verifyNoInteractions(service);
  mvc.perform(post("/configuracion/inicio/textos").session(session).param("token","real").param("texto.heroTitulo","Otro título").param("ignorar","dato"))
    .andExpect(redirectedUrl("/configuracion/gestion#pagina-publica")).andExpect(flash().attribute("success","Textos de la página pública actualizados correctamente."));
  verify(service).textos(java.util.Map.of("heroTitulo","Otro título"));
 }
 @Test void datosCompartidosDesdePaginaPublicaNoRequierenSubirUnLogo() throws Exception {
  var controller=new ConfiguracionController();var marca=mock(LogoConfigService.class);
  org.springframework.test.util.ReflectionTestUtils.setField(controller,"logoConfigService",marca);
  var config=new LogoConfig();config.setRutaLogo("/imagenes/logo/actual.png");config.setRutaLogoCatalogo("/imagenes/logo/publico.png");
  when(marca.obtenerConfig()).thenReturn(config);
  var session=new MockHttpSession();var u=mock(Usuario.class);var perfil=mock(Perfil.class);
  when(u.getPerfil()).thenReturn(perfil);when(perfil.getNombre()).thenReturn("administrador");when(perfil.getEsSuperAdmin()).thenReturn(true);session.setAttribute("usuarioLogeado",u);
  var mvc=MockMvcBuilders.standaloneSetup(controller).build();
  mvc.perform(post("/configuracion/logo/guardar").session(session).param("paginaPublica","true")
   .param("nombreEmpresa","Empresa renovada").param("colorPrimario","#123456").param("colorSecundario","#abcdef"))
   .andExpect(redirectedUrl("/configuracion/gestion#pagina-publica"));
  verify(marca).guardar(config);
  org.junit.jupiter.api.Assertions.assertEquals("Empresa renovada",config.getNombreEmpresa());
  org.junit.jupiter.api.Assertions.assertEquals("/imagenes/logo/actual.png",config.getRutaLogo());
  org.junit.jupiter.api.Assertions.assertEquals("/imagenes/logo/publico.png",config.getRutaLogoCatalogo());
 }
}
