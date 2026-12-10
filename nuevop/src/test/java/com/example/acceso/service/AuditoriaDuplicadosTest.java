package com.example.acceso.service;
import com.example.acceso.config.AuditoriaInterceptor;
import com.example.acceso.model.Usuario;
import com.example.acceso.repository.EventoAuditoriaRepository;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.*;
import org.springframework.web.context.request.*;
import org.springframework.transaction.support.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class AuditoriaDuplicadosTest {
 private MockHttpServletRequest request(){var r=new MockHttpServletRequest("POST","/clientes/guardar");r.getSession().setAttribute("usuarioLogeado",new Usuario());return r;}
 @Test void cambioConfirmadoGeneraSoloRegistroDeNegocio(){
  var repo=mock(EventoAuditoriaRepository.class);var s=new AuditoriaService(repo);var r=request();var response=new MockHttpServletResponse();response.setStatus(302);
  RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(r));
  try{s.registrar(new Usuario(),"Cliente modificado","cliente/2",null,"Celular actualizado");new AuditoriaInterceptor(s).afterCompletion(r,response,null,null);verify(repo,times(1)).save(any());}finally{RequestContextHolder.resetRequestAttributes();}
 }
 @Test void transaccionSoloMarcaActividadDespuesDelCommit(){
  var s=new AuditoriaService(mock(EventoAuditoriaRepository.class));var r=request();RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(r));TransactionSynchronizationManager.initSynchronization();
  try{s.registrar(null,"Cliente modificado","cliente/2",null,"Cambio");assertNull(r.getAttribute(AuditoriaService.ACTIVIDAD_CONFIRMADA));for(var sync:TransactionSynchronizationManager.getSynchronizations())sync.afterCommit();assertEquals(true,r.getAttribute(AuditoriaService.ACTIVIDAD_CONFIRMADA));}finally{TransactionSynchronizationManager.clearSynchronization();RequestContextHolder.resetRequestAttributes();}
 }
 @Test void rollbackNoSuprimeRegistroTecnico(){
  var repo=mock(EventoAuditoriaRepository.class);var s=new AuditoriaService(repo);var r=request();RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(r));TransactionSynchronizationManager.initSynchronization();
  try{s.registrar(null,"Cliente modificado","cliente/2",null,"Cambio");for(var sync:TransactionSynchronizationManager.getSynchronizations())sync.afterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK);assertNull(r.getAttribute(AuditoriaService.ACTIVIDAD_CONFIRMADA));}finally{TransactionSynchronizationManager.clearSynchronization();RequestContextHolder.resetRequestAttributes();}
 }
 @Test void peticionSinActividadEspecificaConservaAuditoria(){var s=mock(AuditoriaService.class);new AuditoriaInterceptor(s).afterCompletion(request(),new MockHttpServletResponse(),null,null);verify(s).registrar(any(),eq("Solicitud HTTP: POST"),eq("/clientes/guardar"),isNull(),anyString());}
 @Test void falloHttpConservaAuditoriaAunqueHayaOtraActividad(){var s=mock(AuditoriaService.class);var r=request();r.setAttribute(AuditoriaService.ACTIVIDAD_CONFIRMADA,true);var response=new MockHttpServletResponse();response.setStatus(500);new AuditoriaInterceptor(s).afterCompletion(r,response,null,null);verify(s).registrar(any(),eq("Solicitud HTTP fallida: POST"),anyString(),isNull(),anyString());}
}
