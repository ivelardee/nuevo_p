package com.example.acceso.service;
import com.example.acceso.model.*;
import com.example.acceso.repository.ClienteRepository;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class ClienteAuditoriaTest {
 private final ClienteRepository repo=mock(ClienteRepository.class);
 private final AuditoriaService auditoria=mock(AuditoriaService.class);
 private final Usuario autor=new Usuario();
 private ClienteService servicio(){var s=new ClienteService();ReflectionTestUtils.setField(s,"repository",repo);ReflectionTestUtils.setField(s,"auditoria",auditoria);when(auditoria.actual()).thenReturn(autor);return s;}
 private Cliente cliente(Long id){var c=new Cliente();c.setId(id);c.setNombre("Maria Perez");c.setDocumento("12345678");return c;}
 @Test void creacionIncluyeAutorIdYDatosDelCliente(){
  var s=servicio();var c=cliente(null);when(repo.save(c)).thenAnswer(i->{c.setId(9L);return c;});s.guardar(c);
  verify(auditoria).registrar(eq(autor),eq("Cliente creado"),eq("cliente/9"),isNull(),contains("\"documento\":\"12345678\""));
 }
 @Test void modificacionNoSeConfundeConCreacion(){
  var s=servicio();var c=cliente(9L);when(repo.findById(9L)).thenReturn(Optional.of(c));when(repo.save(c)).thenReturn(c);when(auditoria.anterior("cliente",9L)).thenReturn("ANTES");s.guardar(c);
  verify(auditoria).registrar(eq(autor),eq("Cliente modificado"),eq("cliente/9"),eq("ANTES"),contains("Maria Perez"));
 }
 @Test void eliminacionConservaEstadoAnterior(){
  var s=servicio();var c=cliente(9L);when(repo.findById(9L)).thenReturn(Optional.of(c));s.eliminar(9L);
  verify(auditoria).registrar(eq(autor),eq("Cliente eliminado"),eq("cliente/9"),contains("\"estado\":1"),contains("\"estado\":2"));assertEquals(2,c.getEstado());
 }
 @Test void falloDeGuardadoNoRegistraExito(){
  var s=servicio();var c=cliente(null);when(repo.save(c)).thenThrow(new IllegalStateException("Error"));
  assertThrows(IllegalStateException.class,()->s.guardar(c));verify(auditoria,never()).registrar(any(),anyString(),anyString(),any(),any());
 }
 @Test void clienteInexistenteNoGeneraEliminacion(){var s=servicio();when(repo.findById(9L)).thenReturn(Optional.empty());s.eliminar(9L);verify(auditoria,never()).registrar(any(),anyString(),anyString(),any(),any());}
}
