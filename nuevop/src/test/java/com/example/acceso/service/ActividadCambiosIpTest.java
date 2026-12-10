package com.example.acceso.service;
import com.example.acceso.model.*;
import com.example.acceso.repository.EventoAuditoriaRepository;
import com.example.acceso.util.ActividadPresentacion;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.*;
import org.springframework.test.util.ReflectionTestUtils;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class ActividadCambiosIpTest {
 @Test void muestraCelularAnteriorYActualSinMostrarCamposSinCambios(){
  var e=new EventoAuditoria();e.setAccion("Cliente modificado");e.setRecurso("cliente/1");
  e.setAnterior(ActividadPresentacion.serializar(java.util.Map.of("nombre","Maria","celular","000","estado",1)));
  e.setPosterior(ActividadPresentacion.serializar(java.util.Map.of("nombre","Maria","celular","111","estado",1)));
  var resultado=new ActividadPresentacion().resultado(e);assertTrue(resultado.contains("Celular: de 000 a 111."));assertEquals(2,resultado.size());
 }
 @Test void conservaCerosInicialesComoCambiosDeDocumento(){
  var e=new EventoAuditoria();e.setAccion("Cliente modificado");e.setRecurso("cliente/1");e.setAnterior("Nombre=Maria documento=01234567 estado=1");e.setPosterior("Nombre=Maria documento=12345670 estado=1");
  assertTrue(new ActividadPresentacion().resultado(e).stream().anyMatch(s->s.contains("01234567")&&s.contains("12345670")));
 }
 @Test void capturaIpRemotaSinConfiarEnCabeceraFalsificada(){
  var repo=mock(EventoAuditoriaRepository.class);var s=new AuditoriaService(repo);var request=new MockHttpServletRequest();request.setRemoteAddr("192.168.1.20");request.addHeader("X-Forwarded-For","8.8.8.8");
  RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
  try{s.registrar(null,"Cliente creado","cliente/1",null,"Maria");var captor=org.mockito.ArgumentCaptor.forClass(EventoAuditoria.class);verify(repo).save(captor.capture());assertEquals("192.168.1.20",captor.getValue().getIp());}finally{RequestContextHolder.resetRequestAttributes();}
 }
 @Test void procesosSinPeticionNoInventanIp(){var repo=mock(EventoAuditoriaRepository.class);new AuditoriaService(repo).registrar(null,"Tarea","sistema",null,null);var captor=org.mockito.ArgumentCaptor.forClass(EventoAuditoria.class);verify(repo).save(captor.capture());assertNull(captor.getValue().getIp());}
 @Test void capturaBasePersistidaAntesDeModificarCliente(){
  var repo=mock(EventoAuditoriaRepository.class);var s=new AuditoriaService(repo);var jdbc=mock(org.springframework.jdbc.core.JdbcTemplate.class);ReflectionTestUtils.setField(s,"jdbc",jdbc);
  when(jdbc.queryForList(anyString(),eq(1L))).thenReturn(java.util.List.of(java.util.Map.of("celular","000","nombre","Maria")));
  assertTrue(s.anterior("cliente",1L).contains("000"));verify(jdbc).queryForList(contains("for update"),eq(1L));
 }
 @Test void migracionConservaEventosAnterioresYPermiteGuardarIp() throws Exception {
  try(var connection=java.sql.DriverManager.getConnection("jdbc:h2:mem:auditoria_ip");var st=connection.createStatement()) {
   st.execute("create table evento_auditoria(id bigint primary key)");st.execute("insert into evento_auditoria(id) values(1)");
   st.execute(java.nio.file.Files.readString(java.nio.file.Path.of("src/main/resources/db/migration/V3__ip_eventos_auditoria.sql")));
   try(var rs=st.executeQuery("select ip from evento_auditoria where id=1")){assertTrue(rs.next());assertNull(rs.getString(1));}
   st.execute("insert into evento_auditoria(id,ip) values(2,'192.168.1.20')");
   try(var rs=st.executeQuery("select ip from evento_auditoria where id=2")){assertTrue(rs.next());assertEquals("192.168.1.20",rs.getString(1));}
  }
 }

}
