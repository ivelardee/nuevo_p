package com.example.acceso.service;

import com.example.acceso.model.*;
import com.example.acceso.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AuditoriaActividadTest {
 @Test void usuarioCreadoRegistraCuentaYPerfilSinContrasena(){
  var repo=mock(UsuarioRepository.class); var encoder=mock(org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder.class);
  var servicio=new UsuarioService(repo,encoder,mock(CorreoService.class),new java.security.SecureRandom());
  var eventos=mock(EventoAuditoriaRepository.class); var auditoria=new AuditoriaService(eventos);
  ReflectionTestUtils.setField(servicio,"auditoria",auditoria);
  var u=new Usuario();u.setNombre("Maria Perez");u.setUsuario("maria");u.setClave("clave-secreta");u.setActivo(true);
  var perfil=new Perfil();perfil.setNombre("Vendedor");u.setPerfil(perfil);
  when(encoder.encode(anyString())).thenReturn("hash-secreto");
  when(repo.save(any())).thenAnswer(i->{Usuario guardado=i.getArgument(0);guardado.setId(7L);return guardado;});
  servicio.guardarUsuario(u);
  var captura=org.mockito.ArgumentCaptor.forClass(EventoAuditoria.class);verify(eventos).save(captura.capture());
  var e=captura.getValue();assertEquals("Usuario creado",e.getAccion());assertEquals("usuario/7",e.getRecurso());
  assertTrue(e.getPosterior().contains("maria"));assertTrue(e.getPosterior().contains("Vendedor"));
  assertFalse(e.getPosterior().contains("secreta"));assertFalse(e.getPosterior().contains("hash-secreto"));
 }
 @Test void errorDePersistenciaNoRegistraUsuarioCreado(){
  var repo=mock(UsuarioRepository.class);var servicio=new UsuarioService(repo,mock(org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder.class),mock(CorreoService.class),new java.security.SecureRandom());
  var auditoria=mock(AuditoriaService.class);ReflectionTestUtils.setField(servicio,"auditoria",auditoria);
  var u=new Usuario();u.setNombre("Maria Perez");u.setUsuario("maria");when(repo.save(any())).thenThrow(new IllegalStateException("Fallo"));
  assertThrows(IllegalStateException.class,()->servicio.guardarUsuario(u));verifyNoInteractions(auditoria);
 }
}
