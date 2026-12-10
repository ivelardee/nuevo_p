package com.example.acceso.controller;
import com.example.acceso.model.Cliente;
import com.example.acceso.service.*;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class VentaClienteBusquedaTest {
 private final ClienteService clientes=mock(ClienteService.class);
 private final ApiService api=mock(ApiService.class);
 private VentaController controller(){var c=new VentaController();ReflectionTestUtils.setField(c,"clienteService",clientes);ReflectionTestUtils.setField(c,"apiService",api);return c;}
 @Test void dniYRucRegistradosNoConsumenApiNiModificanCliente(){
  var c=controller();for(String d:new String[]{"12345678","20123456789"}){
   var cliente=new Cliente();cliente.setDocumento(d);cliente.setNombre("NOMBRE LOCAL");when(clientes.buscarPorDocumento(d)).thenReturn(cliente);
   var r=c.buscarCliente(d);assertEquals("NOMBRE LOCAL",r.get("nombre_completo"));assertEquals("BD",r.get("origen"));
   assertEquals(true,c.buscarClienteBD(d).get("existe"));
  }
  verifyNoInteractions(api);verify(clientes,never()).guardar(any());
 }
 @Test void consultaApiSoloTrasNoEncontrarDniORuc(){
  var c=controller();for(String d:new String[]{"12345678","20123456789"}){
   when(api.consultarDocumento(d)).thenReturn(Map.of("nombre_completo","NOMBRE API"));
   var r=c.buscarCliente(d);assertEquals("NOMBRE API",r.get("nombre_completo"));assertEquals("API",r.get("origen"));
   var orden=inOrder(clientes,api);orden.verify(clientes).buscarPorDocumento(d);orden.verify(api).consultarDocumento(d);
  }
 }
 @Test void consultaLocalSinCoincidenciaNoLlamaApi(){assertEquals(false,controller().buscarClienteBD("12345678").get("existe"));verifyNoInteractions(api);}
 @Test void documentoInvalidoNoConsultaNingunaFuente(){assertEquals(true,controller().buscarCliente("123").get("error"));verifyNoInteractions(api,clientes);}
 @Test void errorDeBaseDeDatosNoDisparaConsultaPagada(){when(clientes.buscarPorDocumento(anyString())).thenThrow(new IllegalStateException("BD no disponible"));assertThrows(IllegalStateException.class,()->controller().buscarCliente("12345678"));verifyNoInteractions(api);}
 @Test void errorApiConservaMensaje(){when(api.consultarDocumento("12345678")).thenReturn(Map.of("error",true,"mensaje","No disponible"));assertEquals("No disponible",controller().buscarCliente("12345678").get("mensaje"));}
}
