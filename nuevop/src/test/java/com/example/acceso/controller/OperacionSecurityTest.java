package com.example.acceso.controller;
import com.example.acceso.config.OperacionSecurityInterceptor;
import com.example.acceso.model.Usuario;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.*;
import static org.junit.jupiter.api.Assertions.*;
class OperacionSecurityTest {
 OperacionSecurityInterceptor seguridad=new OperacionSecurityInterceptor(true);
 @Test void bloqueaLecturasAdministrativasAnonimas() throws Exception{var r=new MockHttpServletRequest("GET","/ventas/detalle/1");var respuesta=new MockHttpServletResponse();assertFalse(seguridad.preHandle(r,respuesta,new Object()));assertEquals(401,respuesta.getStatus());}
 @Test void permiteCatalogoPublico()throws Exception{assertTrue(seguridad.preHandle(new MockHttpServletRequest("GET","/catalogo"),new MockHttpServletResponse(),new Object()));}
 @Test void exigeTokenEnOperacionAutenticada()throws Exception{var s=new MockHttpSession();s.setAttribute("usuarioLogeado",new Usuario());String token=OperacionSecurityInterceptor.token(s);var r=new MockHttpServletRequest("POST","/ventas/guardar");r.setSession(s);var respuesta=new MockHttpServletResponse();assertFalse(seguridad.preHandle(r,respuesta,new Object()));assertEquals(403,respuesta.getStatus());r.addHeader("X-CSRF-TOKEN",token);assertTrue(seguridad.preHandle(r,new MockHttpServletResponse(),new Object()));}
 @Test void formularioLoginTambienExigeToken()throws Exception{var s=new MockHttpSession();String token=OperacionSecurityInterceptor.token(s);var r=new MockHttpServletRequest("POST","/login");r.setSession(s);assertFalse(seguridad.preHandle(r,new MockHttpServletResponse(),new Object()));r.addParameter("_csrf",token);assertTrue(seguridad.preHandle(r,new MockHttpServletResponse(),new Object()));}
}
