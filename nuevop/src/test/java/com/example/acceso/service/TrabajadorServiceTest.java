package com.example.acceso.service;
import com.example.acceso.model.*;
import com.example.acceso.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class TrabajadorServiceTest {
 UsuarioRepository usuarios=mock(UsuarioRepository.class);
 PerfilRepository perfiles=mock(PerfilRepository.class);
 BCryptPasswordEncoder encoder=mock(BCryptPasswordEncoder.class);
 TrabajadorService service=new TrabajadorService(usuarios,perfiles,encoder);
 @Test void registraSoloNombreYDniSinSedeYActivo() {
  Perfil perfil=new Perfil();perfil.setNombre("Personal sin acceso");when(perfiles.findByNombreIgnoreCase("Personal sin acceso")).thenReturn(Optional.of(perfil));
  when(encoder.encode(any())).thenReturn("clave-aleatoria");
  service.guardar(null,"  Ana   Perez  ","00123456");
  var captor=org.mockito.ArgumentCaptor.forClass(Usuario.class);verify(usuarios).save(captor.capture());
  Usuario u=captor.getValue();assertEquals("Ana Perez",u.getNombre());assertEquals("00123456",u.getDniTrabajador());
  assertNull(u.getUbicacionInventario());assertTrue(u.getTrabajador());assertTrue(u.getActivo());assertEquals(1,u.getEstado());assertSame(perfil,u.getPerfil());
 }
 @Test void dniDebeTenerOchoDigitos() {
  for(String dni:Arrays.asList(null,"","1234567","123456789","12ABC678"))assertThrows(IllegalArgumentException.class,()->service.guardar(null,"Ana Perez",dni));
  verify(usuarios,never()).save(any());
 }
 @Test void rechazaDniDuplicado() {
  Usuario otro=new Usuario();otro.setId(2L);when(usuarios.findByDniTrabajador("12345678")).thenReturn(Optional.of(otro));
  assertThrows(IllegalArgumentException.class,()->service.guardar(null,"Ana Perez","12345678"));verify(usuarios,never()).save(any());
 }
 @Test void editarConservaEstadoSedeYAccesoExistentes() {
  Usuario u=new Usuario();u.setId(2L);u.setTrabajador(true);u.setActivo(false);u.setUsuario("anterior");u.setClave("secreto");
  UbicacionInventario sede=new UbicacionInventario();u.setUbicacionInventario(sede);
  when(usuarios.findById(2L)).thenReturn(Optional.of(u));when(usuarios.findByDniTrabajador("12345678")).thenReturn(Optional.of(u));
  service.guardar(2L,"Ana Perez","12345678");assertFalse(u.getActivo());assertSame(sede,u.getUbicacionInventario());assertEquals("anterior",u.getUsuario());assertEquals("secreto",u.getClave());
 }
 @Test void noEditaCuentasAjenasAlPersonal() {
  Usuario u=new Usuario();u.setId(2L);u.setCuentaSucursal(true);when(usuarios.findById(2L)).thenReturn(Optional.of(u));
  assertThrows(IllegalArgumentException.class,()->service.guardar(2L,"Ana Perez","12345678"));verify(usuarios,never()).save(any());
 }
}
