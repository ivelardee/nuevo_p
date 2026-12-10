package com.example.acceso.service;

import com.example.acceso.model.*;
import com.example.acceso.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.transaction.annotation.*;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import java.util.*;

@DataJpaTest(showSql=false,properties={"spring.jpa.database-platform=org.hibernate.dialect.H2Dialect","spring.jpa.hibernate.ddl-auto=create-drop"})
@Import({RegistroClienteService.class,PermisoService.class,ClienteService.class,AuditoriaService.class,BCryptPasswordEncoder.class,CategoriaService.class,ProveedorService.class})
@Transactional(propagation=Propagation.NOT_SUPPORTED)
class CorreccionesIntegridadTest {
 @Autowired RegistroClienteService registro;@Autowired PermisoService permisosService;@Autowired ClienteService clientesService;@Autowired CategoriaService categoriasService;@Autowired ProveedorService proveedoresService;
 @Autowired ClienteRepository clientes;@MockitoSpyBean UsuarioRepository usuarios;@Autowired PerfilRepository perfiles;@Autowired OpcioRepository opciones;@MockitoSpyBean PermisoRepository permisos;@Autowired EventoAuditoriaRepository eventos;
 @Autowired org.springframework.transaction.PlatformTransactionManager tm;
 private void tx(Runnable r){new TransactionTemplate(tm).executeWithoutResult(s->r.run());}
 private Cliente cliente(String doc){var c=new Cliente();c.setNombre("Cliente original");c.setDocumento(doc);c.setCorreo("original@example.invalid");return clientes.saveAndFlush(c);}
 @Test void registroNoModificaClienteExistenteSinCuenta(){
  var c=cliente("70000001");assertThrows(IllegalArgumentException.class,()->registro.registrar("Intruso","70000001","nuevo1@example.invalid",null,null,"clave123"));
  var actual=clientes.findById(c.getId()).orElseThrow();assertEquals("Cliente original",actual.getNombre());assertEquals("original@example.invalid",actual.getCorreo());assertTrue(usuarios.findByUsuario("nuevo1@example.invalid").isEmpty());
 }
 @Test void registroNoModificaClienteConCuenta(){
  registro.registrar("Titular","70000002","titular@example.invalid",null,null,"clave123");
  assertThrows(IllegalArgumentException.class,()->registro.registrar("Intruso","70000002","otro@example.invalid",null,null,"clave123"));assertEquals("Titular",clientes.findByDocumento("70000002").orElseThrow().getNombre());
 }
 @Test void falloAlGuardarUsuarioRevierteClienteYPerfil(){
  doThrow(new org.springframework.dao.DataIntegrityViolationException("Fallo simulado")).when(usuarios).saveAndFlush(any(Usuario.class));
  assertThrows(org.springframework.dao.DataIntegrityViolationException.class,()->registro.registrar("Nuevo cliente","70000003","fallo@example.invalid",null,null,"clave123"));assertTrue(clientes.findByDocumento("70000003").isEmpty());assertTrue(usuarios.findByUsuario("fallo@example.invalid").isEmpty());
 }
 @Test void registroNuevoGuardaCuentaVinculadaConClaveCifrada(){
  registro.registrar("Nuevo cliente","70000004","nuevo4@example.invalid",null,null,"clave123");var u=usuarios.findByUsuario("nuevo4@example.invalid").orElseThrow();assertEquals("70000004",u.getCliente().getDocumento());assertTrue(new BCryptPasswordEncoder().matches("clave123",u.getClave()));
 }
 private Perfil perfilConPermiso(){
  return new TransactionTemplate(tm).execute(s->{var p=new Perfil();p.setNombre("Perfil "+UUID.randomUUID());p=perfiles.saveAndFlush(p);var o=opciones.saveAndFlush(new Opcion("Opcion "+UUID.randomUUID()));var permiso=new Permiso();permiso.setPerfil(p);permiso.setOpcion(o);permiso.setPuedeVer(true);permisos.saveAndFlush(permiso);return p;});
 }
 @Test void opcionInvalidaNoEliminaPermisosOriginales(){var p=perfilConPermiso();assertThrows(IllegalArgumentException.class,()->permisosService.reemplazar(p.getId(),List.of(Map.of("opcionId",-99,"permiso","ver"))));assertEquals(1,permisos.findByPerfil(p).size());}
 @Test void tipoInvalidoNoEliminaPermisosOriginales(){var p=perfilConPermiso();assertThrows(IllegalArgumentException.class,()->permisosService.reemplazar(p.getId(),List.of(Map.of("opcionId",1,"permiso","inventado"))));assertEquals(1,permisos.findByPerfil(p).size());}
 @Test void falloTrasBorrarRevierteElReemplazoDePermisos(){
  var p=perfilConPermiso();var original=permisos.findByPerfil(p).getFirst();Long id=original.getOpcion().getId();
  doThrow(new org.springframework.dao.DataIntegrityViolationException("Fallo simulado")).when(permisos).saveAllAndFlush(any());
  assertThrows(org.springframework.dao.DataIntegrityViolationException.class,()->permisosService.reemplazar(p.getId(),List.of(Map.of("opcionId",id,"permiso","editar"))));
  var despues=permisos.findByPerfil(p);assertEquals(1,despues.size());assertEquals(original.getId(),despues.getFirst().getId());assertTrue(despues.getFirst().isPuedeVer());
 }
 @Test void reemplazoValidoYRevocacionTotalSonAuditados(){
  var p=perfilConPermiso();Long opcion=permisos.findByPerfil(p).getFirst().getOpcion().getId();permisosService.reemplazar(p.getId(),List.of(Map.of("opcionId",opcion,"permiso","editar")));
  assertTrue(permisos.findByPerfil(p).getFirst().isPuedeEditar());assertFalse(permisos.findByPerfil(p).getFirst().isPuedeVer());permisosService.reemplazar(p.getId(),List.of());assertTrue(permisos.findByPerfil(p).isEmpty());assertTrue(eventos.findAll().stream().anyMatch(e->("perfil/"+p.getId()).equals(e.getRecurso())&&e.getAnterior()!=null));
 }
 @Test void editarClienteInactivoPreservaEstadoYRegistraSoloCambioReal(){
  var c=cliente("70000005");c.setEstado(0);clientes.saveAndFlush(c);var formulario=new Cliente();formulario.setId(c.getId());formulario.setNombre(c.getNombre());formulario.setDocumento(c.getDocumento());formulario.setCorreo(c.getCorreo());formulario.setCelular("949285522");clientesService.guardar(formulario);
  assertEquals(0,clientes.findById(c.getId()).orElseThrow().getEstado());var e=eventos.findAll().stream().filter(x->("cliente/"+c.getId()).equals(x.getRecurso())).findFirst().orElseThrow();assertTrue(e.getAnterior().contains("\"estado\":0"));assertTrue(e.getPosterior().contains("949285522"));
 }
 @Test void categoriaYProveedorConservanCambiosAnteriores(){
  var c=new Categoria();c.setNombre("Categoria inicial");categoriasService.guardar(c);var editada=new Categoria();editada.setId(c.getId());editada.setNombre("Categoria editada");categoriasService.guardar(editada);
  var p=new Proveedor();p.setDocumento("20123456789");p.setRazonSocial("Proveedor inicial");proveedoresService.guardar(p);proveedoresService.cambiarEstado(p.getId());
  assertTrue(eventos.findAll().stream().anyMatch(e->"Categoria modificada".equals(e.getAccion())&&e.getAnterior().contains("Categoria inicial")&&e.getPosterior().contains("Categoria editada")));
  assertTrue(eventos.findAll().stream().anyMatch(e->"Estado de proveedor modificado".equals(e.getAccion())&&e.getAnterior().contains("true")&&e.getPosterior().contains("false")));
 }
}
