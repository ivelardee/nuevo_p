package com.example.acceso.controller;

import com.example.acceso.model.*;
import com.example.acceso.service.*;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ClienteDocumentoControllerTest {
 private final ApiService api=mock(ApiService.class);
 private final ClienteService clientes=mock(ClienteService.class);
 private ClienteController controller(){
  var c=new ClienteController();ReflectionTestUtils.setField(c,"apiService",api);ReflectionTestUtils.setField(c,"clienteService",clientes);return c;
 }
 private MockHttpSession admin(){var s=new MockHttpSession();var u=new Usuario();var p=new Perfil();p.setNombre("administrador");p.setEsSuperAdmin(true);u.setPerfil(p);s.setAttribute("usuarioLogeado",u);return s;}
 @Test void consultaDniYRucPorApi(){
  var c=controller();for(String d:new String[]{"12345678","20123456789"}){
   when(api.consultarDocumento(d)).thenReturn(Map.of("nombre_completo","NOMBRE VERIFICADO"));
   var r=c.buscarDocumento(d,admin());assertEquals(200,r.getStatusCode().value());assertEquals("NOMBRE VERIFICADO",r.getBody().get("nombre_completo"));verify(api).consultarDocumento(d);
  }
 }
 @Test void noConsultaDocumentosInvalidosNiUsuariosSinPermiso(){
  var c=controller();assertEquals(400,c.buscarDocumento("123",admin()).getStatusCode().value());
  assertEquals(401,c.buscarDocumento("12345678",new MockHttpSession()).getStatusCode().value());
  var s=new MockHttpSession();s.setAttribute("usuarioLogeado",new Usuario());assertEquals(403,c.buscarDocumento("12345678",s).getStatusCode().value());verifyNoInteractions(api);
 }
 @Test void guardarUsaNombreDeApiEnLugarDelNombreManipulado(){
  when(api.consultarDocumento("12345678")).thenReturn(Map.of("nombre_completo","NOMBRE VERIFICADO"));
  var cliente=new Cliente();cliente.setDocumento("12345678");cliente.setNombre("OTRO NOMBRE");
  controller().guardarCliente(cliente,admin(),new RedirectAttributesModelMap());
  assertEquals("NOMBRE VERIFICADO",cliente.getNombre());verify(clientes).guardar(cliente);
 }
 @Test void falloApiONombreVacioImpideGuardar(){
  for(var datos:java.util.List.of(Map.<String,Object>of("error",true,"mensaje","Servicio no disponible"),Map.<String,Object>of())){
   when(api.consultarDocumento("12345678")).thenReturn(datos);
   var cliente=new Cliente();cliente.setDocumento("12345678");var flash=new RedirectAttributesModelMap();
   controller().guardarCliente(cliente,admin(),flash);assertTrue(flash.getFlashAttributes().containsKey("error"));verify(clientes,never()).guardar(any());
  }
 }
 @Test void documentoDuplicadoImpideGuardar(){
  when(api.consultarDocumento("12345678")).thenReturn(Map.of("nombre_completo","NOMBRE"));
  var existente=new Cliente();existente.setId(8L);when(clientes.buscarPorDocumento("12345678")).thenReturn(existente);
  var nuevo=new Cliente();nuevo.setDocumento("12345678");var flash=new RedirectAttributesModelMap();
  controller().guardarCliente(nuevo,admin(),flash);assertTrue(flash.getFlashAttributes().containsKey("error"));verify(clientes,never()).guardar(any());
 }
 @Test void editarContactoConservaNombreYEstadoSinConsultarApi(){
  var original=new Cliente();original.setId(8L);original.setDocumento("12345678");original.setNombre("NOMBRE LOCAL");original.setEstado(0);
  when(clientes.buscarPorId(8L)).thenReturn(original);when(clientes.buscarPorDocumento("12345678")).thenReturn(original);
  var formulario=new Cliente();formulario.setId(8L);formulario.setDocumento("12345678");formulario.setNombre("MANIPULADO");formulario.setCelular("949285522");
  controller().guardarCliente(formulario,admin(),new RedirectAttributesModelMap());
  assertEquals(0,formulario.getEstado());assertEquals("NOMBRE LOCAL",formulario.getNombre());verifyNoInteractions(api);verify(clientes).guardar(formulario);
 }
 @Test void consultaYGuardadoReutilizanValidacionDeLaMismaSesion(){
  var session=admin();var c=controller();when(api.consultarDocumento("12345678")).thenReturn(Map.of("nombre_completo","VERIFICADO"));
  c.buscarDocumento("12345678",session);var nuevo=new Cliente();nuevo.setDocumento("12345678");nuevo.setNombre("MANIPULADO");c.guardarCliente(nuevo,session,new RedirectAttributesModelMap());
  verify(api,times(1)).consultarDocumento("12345678");assertEquals("VERIFICADO",nuevo.getNombre());
 }
 @Test void validacionNoSeComparteEntreSesiones(){
  var c=controller();when(api.consultarDocumento("12345678")).thenReturn(Map.of("nombre_completo","VERIFICADO"));c.buscarDocumento("12345678",admin());c.buscarDocumento("12345678",admin());verify(api,times(2)).consultarDocumento("12345678");
 }

}
