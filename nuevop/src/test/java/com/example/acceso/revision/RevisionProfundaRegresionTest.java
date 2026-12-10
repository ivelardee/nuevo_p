package com.example.acceso.revision;

import com.example.acceso.AccesoApplication;
import com.example.acceso.model.*;
import com.example.acceso.repository.*;
import com.example.acceso.service.*;
import com.example.acceso.config.OperacionSecurityInterceptor;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.http.MediaType;
import org.springframework.transaction.annotation.*;
import org.springframework.transaction.support.TransactionTemplate;
import java.util.*;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

/** Regresion de los ocho fallos reproducidos: exige el comportamiento corregido. */
@SpringBootTest(classes=AccesoApplication.class,properties={
 "spring.config.location=classpath:/application-e2e.properties",
 "spring.datasource.url=jdbc:h2:mem:revision_profunda;MODE=MySQL;DB_CLOSE_DELAY=-1",
 "file.upload-dir-usuarios=target/revision-profunda/usuarios/",
 "file.upload-dir-productos=target/revision-profunda/productos/",
 "file.home-dir=target/revision-profunda/contenido"})
@AutoConfigureMockMvc
@Transactional
class RevisionProfundaRegresionTest {
 @Autowired MockMvc mvc;@Autowired EntityManager em;
 @Autowired PerfilRepository perfiles;@Autowired UsuarioRepository usuarios;@Autowired PermisoRepository permisos;@Autowired OpcioRepository opciones;
 @Autowired ClienteRepository clientes;@Autowired ProductoRepository productos;@Autowired InventarioUbicacionRepository inventarios;@Autowired UbicacionInventarioRepository ubicaciones;@Autowired SerieComprobanteRepository series;
 @Autowired PermisoService permisosService;@Autowired UsuarioService usuariosService;@Autowired CajaService cajas;@Autowired VentaService ventas;
 @Autowired org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder encoder;
 @Autowired com.fasterxml.jackson.databind.ObjectMapper json;
 @Autowired org.springframework.transaction.PlatformTransactionManager tm;
 @Autowired UsuarioImagenService imagenes;
 static final List<Map<String,Object>> evidencia=new java.util.concurrent.CopyOnWriteArrayList<>();
 void observar(String id,String esperado,Object observado){evidencia.add(Map.of("caso",id,"esperado",esperado,"observado",observado));}
 Perfil perfil(String nombre){var p=new Perfil();p.setNombre(nombre);return perfiles.saveAndFlush(p);}
 Usuario usuario(Perfil p){var u=new Usuario();u.setUsuario("revision_"+UUID.randomUUID().toString().replace("-",""));u.setNombre("Usuario de revision");u.setClave(encoder.encode("Revision123!"));u.setPerfil(p);return usuarios.saveAndFlush(u);}
 Permiso permiso(Perfil p,String modulo,boolean ver,boolean crear,boolean editar){
  var o=opciones.findByNombre(modulo).orElseGet(()->opciones.save(new Opcion(modulo)));
  var pe=new Permiso();pe.setPerfil(p);pe.setOpcion(o);pe.setPuedeVer(ver);pe.setPuedeCrear(crear);pe.setPuedeEditar(editar);return permisos.saveAndFlush(pe);
 }
 MockHttpSession sesion(Usuario u){var s=new MockHttpSession();s.setAttribute("usuarioLogeado",u);s.setAttribute("misPermisos",new ArrayList<>(permisos.findByPerfil(u.getPerfil())));return s;}
 Producto producto(int stock){var p=new Producto();p.setNombre("Producto de revision");p.setPrecio(10.0);p.setStock(stock);p.setEstado(1);p.setCategoria(null);p.setProveedor(null);return productos.saveAndFlush(p);}
 @AfterAll static void guardarEvidencia()throws Exception{var p=java.nio.file.Path.of("target/ocho-regresion-evidencia.json");java.nio.file.Files.createDirectories(p.getParent());java.nio.file.Files.writeString(p,new com.fasterxml.jackson.databind.ObjectMapper().writerWithDefaultPrettyPrinter().writeValueAsString(evidencia));}

 @Test void sucursalPuedePasarDeVentasAPago()throws Exception{
  var p=perfil("Sucursal de revision");permiso(p,"Nueva Venta",true,true,false);var u=usuario(p);u.setCuentaSucursal(true);usuarios.saveAndFlush(u);var s=sesion(u);
  int ventasStatus=mvc.perform(get("/ventas/nueva").session(s)).andReturn().getResponse().getStatus();
  int pagoStatus=mvc.perform(get("/ventas/pago").session(s)).andReturn().getResponse().getStatus();
  assertEquals(200,ventasStatus);assertEquals(200,pagoStatus);
  observar("F1-sucursal-pago","GET /ventas/pago permitido para cuenta de sucursal con permiso de venta",Map.of("ventas",ventasStatus,"pago",pagoStatus));
 }
 @Test void revocacionEsEfectivaEnSesionAbierta()throws Exception{
  var p=perfil("Permisos revocados revision");permiso(p,"Gestión de Clientes",true,false,false);var u=usuario(p);var s=sesion(u);
  assertEquals(200,mvc.perform(get("/clientes/listar").session(s)).andReturn().getResponse().getStatus());
  permisosService.reemplazar(p.getId(),List.of());assertTrue(permisos.findByPerfil(p).isEmpty());
  int status=mvc.perform(get("/clientes/listar").session(s)).andReturn().getResponse().getStatus();assertEquals(403,status);
  observar("F2-permisos-sesion","403 despues de revocar permisos",Map.of("permisosPersistidos",0,"HTTP",status));
 }
 @Test void usuarioEliminadoPierdeAccesoConSesionAbierta()throws Exception{
  var p=perfil("Usuario desactivado revision");permiso(p,"Gestión de Clientes",true,false,false);var u=usuario(p);var s=sesion(u);
  usuariosService.eliminarUsuario(u.getId());em.flush();assertFalse(usuarios.findById(u.getId()).orElseThrow().getActivo());
  int status=mvc.perform(get("/clientes/listar").session(s)).andReturn().getResponse().getStatus();assertEquals(401,status);
  observar("F3-usuario-eliminado-sesion","Rechazar sesion de usuario eliminado o inactivo",Map.of("activo",false,"estado",2,"HTTP",status));
 }
 @Test void perfilProtegidoRechazaEdicionIndividual()throws Exception{
  var gestor=perfil("Gestor de permisos revision");permiso(gestor,"Gestión de Perfiles",true,false,true);var u=usuario(gestor);var s=sesion(u);
  var protegido=perfil("Protegido de revision");protegido.setEsSuperAdmin(true);perfiles.saveAndFlush(protegido);var original=permiso(protegido,"Gestión de Clientes",true,false,false);
  int status=mvc.perform(post("/perfiles/permisos/guardar").session(s).param("_csrf",OperacionSecurityInterceptor.token(s)).param("perfilId",protegido.getId().toString()).param("opcionId",original.getOpcion().getId().toString()).param("puedeVer","false").param("puedeEditar","true")).andReturn().getResponse().getStatus();
  em.flush();em.clear();var cambio=permisos.findById(original.getId()).orElseThrow();assertFalse(cambio.isPuedeEditar());assertTrue(cambio.isPuedeVer());
  observar("F4-perfil-protegido-ruta-individual","Rechazar cambios al perfil protegido en todas las rutas",Map.of("HTTP",status,"perfilProtegido",true,"editarDespues",cambio.isPuedeEditar()));
 }
 @Test void renombrarPerfilNoOtorgaPrivilegios()throws Exception{
  var p=perfil("Editor de perfiles revision");permiso(p,"Gestión de Perfiles",true,false,true);var u=usuario(p);var s=sesion(u);
  assertEquals(403,mvc.perform(get("/clientes/listar").session(s)).andReturn().getResponse().getStatus());
  int guardado=mvc.perform(post("/perfiles/guardar").session(s).param("_csrf",OperacionSecurityInterceptor.token(s)).param("id",p.getId().toString()).param("nombre","Administrador")).andReturn().getResponse().getStatus();
  em.flush();em.clear();var recargado=usuarios.findById(u.getId()).orElseThrow();assertEquals("Editor de perfiles revision",recargado.getPerfil().getNombre());
  var nuevaSesion=new MockHttpSession();
  int login=mvc.perform(post("/login").session(nuevaSesion).param("_csrf",OperacionSecurityInterceptor.token(nuevaSesion)).param("usuario",recargado.getUsuario()).param("clave","Revision123!")).andReturn().getResponse().getStatus();assertEquals(302,login);assertNotNull(nuevaSesion.getAttribute("usuarioLogeado"));
  int despues=mvc.perform(get("/clientes/listar").session(nuevaSesion)).andReturn().getResponse().getStatus();assertEquals(403,despues);
  observar("F5-admin-por-nombre","Renombrar un perfil no debe otorgar privilegios adicionales",Map.of("antesHTTP",403,"guardadoHTTP",guardado,"despuesHTTP",despues,"perfilProtegido",recargado.getPerfil().getEsSuperAdmin()));
 }
 @Test void entradaFueraDeRangoNoAlteraInventario()throws Exception{
  var p=perfil("Inventario revision");permiso(p,"Gestión de Productos",true,false,true);var u=usuario(p);var s=sesion(u);var producto=producto(Integer.MAX_VALUE);
  var response=mvc.perform(post("/inventario/api/movimientos").session(s).param("_csrf",OperacionSecurityInterceptor.token(s)).param("productoId",producto.getId().toString()).param("tipo","ENTRADA").param("motivo","AJUSTE_ENTRADA").param("cantidad","1").param("lote","REVISION-1").param("fechaVencimiento",java.time.LocalDate.now().plusYears(1).toString())).andReturn().getResponse();
  em.flush();em.clear();int stock=productos.findById(producto.getId()).orElseThrow().getStock();assertEquals(400,response.getStatus());assertEquals(Integer.MAX_VALUE,stock);
  observar("F6-overflow-stock","Rechazar cantidad que exceda el rango sin alterar stock",Map.of("HTTP",response.getStatus(),"antes",Integer.MAX_VALUE,"entrada",1,"despues",stock));
 }
 @Test void ventaConservaIdentidadDelCliente()throws Exception{
  var p=perfil("Solo ventas revision");permiso(p,"Nueva Venta",true,true,false);var u=usuario(p);var tienda=new UbicacionInventario();tienda.setCodigo("REV-VENTA");tienda.setNombre("Tienda de revision");tienda.setTipo(UbicacionInventario.Tipo.SUCURSAL);tienda=ubicaciones.saveAndFlush(tienda);u.setUbicacionInventario(tienda);usuarios.saveAndFlush(u);
  var trabajador=usuario(p);trabajador.setTrabajador(true);trabajador.setUbicacionInventario(tienda);usuarios.saveAndFlush(trabajador);
  var producto=producto(10);var inv=new InventarioUbicacion();inv.setProducto(producto);inv.setUbicacion(tienda);inv.setStock(10);inventarios.saveAndFlush(inv);
  var cliente=new Cliente();cliente.setNombre("Nombre original validado");cliente.setDocumento("80000001");cliente=clientes.saveAndFlush(cliente);
  var caja=cajas.abrir(u,tienda.getId(),trabajador.getId(),"AM",java.math.BigDecimal.ZERO);var serie=series.findByNombreIgnoreCase("Nota de Venta").orElseThrow();var s=sesion(u);
  assertEquals(403,mvc.perform(get("/clientes/listar").session(s)).andReturn().getResponse().getStatus());
  var body=new LinkedHashMap<String,Object>();body.put("cajaSesionId",caja.getId());body.put("vendedorId",trabajador.getId());body.put("serieComprobanteId",serie.getId());body.put("documentoCliente",cliente.getDocumento());body.put("nombreCliente","Nombre alterado desde ventas");body.put("formaPago","CONTADO");body.put("metodoPago","EFECTIVO");body.put("montoRecibido",10);body.put("productos",List.of(Map.of("id",producto.getId(),"cantidad",1,"precio",10)));
  var r=mvc.perform(post("/ventas/guardar").session(s).header("X-CSRF-TOKEN",OperacionSecurityInterceptor.token(s)).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body))).andReturn().getResponse();
  assertEquals("success",json.readTree(r.getContentAsString()).path("status").asText(),r.getContentAsString());em.flush();em.clear();String nombre=clientes.findById(cliente.getId()).orElseThrow().getNombre();assertEquals("Nombre original validado",nombre);
  assertEquals("Nombre original validado",ventas.buscarPorId(json.readTree(r.getContentAsString()).path("ventaId").asLong()).getNombreCliente());
  observar("F7-cliente-cambiado-desde-venta","Venta conserva la identidad del cliente registrado",Map.of("puedeConsultarClientesHTTP",403,"venta", "success","nombreGuardado",nombre));
 }

 @Test void formularioRechazadoConservaFotoAnterior()throws Exception{
  var admin=perfiles.findByNombreIgnoreCase("Administrador").orElseThrow();var actor=usuario(admin);var objetivo=usuario(perfil("Foto revision"));objetivo.setFoto("anterior.png");usuarios.saveAndFlush(objetivo);
  var carpeta=java.nio.file.Path.of("target/revision-profunda/usuarios/ID_"+objetivo.getId());java.nio.file.Files.createDirectories(carpeta);var archivo=carpeta.resolve("anterior.png");java.nio.file.Files.writeString(archivo,"Imagen sintetica de revision");var s=sesion(actor);
  var r=mvc.perform(post("/usuarios/guardar").session(s).param("_csrf",OperacionSecurityInterceptor.token(s)).param("id",objetivo.getId().toString()).param("nombre","").param("usuario",objetivo.getUsuario()).param("perfil.id",objetivo.getPerfil().getId().toString()).param("fotoBase64","data:image/png;base64,INVALIDO")).andReturn();
  assertEquals("usuarios",r.getModelAndView().getViewName());assertTrue(r.getModelAndView().getModel().containsKey("errorMensaje"));assertTrue(java.nio.file.Files.exists(archivo));em.clear();assertEquals("anterior.png",usuarios.findById(objetivo.getId()).orElseThrow().getFoto());
  observar("F8-foto-borrada-formulario-invalido","Mantener foto anterior si la edicion se rechaza",Map.of("formularioRechazado",true,"archivoConservado",true,"fotoEnBD","anterior.png"));
 }
 @Test void controlRegistroPublicoNoSobrescribeDocumentoExistente()throws Exception{
  var cliente=new Cliente();cliente.setNombre("Titular original");cliente.setDocumento("80000002");cliente=clientes.saveAndFlush(cliente);var anonimo=new MockHttpSession();
  var r=mvc.perform(post("/registro-cliente").session(anonimo).param("_csrf",OperacionSecurityInterceptor.token(anonimo)).param("nombre","Nombre distinto").param("documento","80000002").param("correo","nuevo@revision.invalid").param("clave","Revision123!")).andReturn();
  assertEquals("registro-cliente",r.getModelAndView().getViewName());assertTrue(r.getModelAndView().getModel().containsKey("error"));em.clear();assertEquals("Titular original",clientes.findById(cliente.getId()).orElseThrow().getNombre());
  observar("C3-registro-publico","Registro rechazado y datos originales conservados",Map.of("rechazado",true,"nombreConservado",true));
 }

 private byte[] png()throws Exception{var salida=new java.io.ByteArrayOutputStream();javax.imageio.ImageIO.write(new java.awt.image.BufferedImage(2,2,java.awt.image.BufferedImage.TYPE_INT_RGB),"png",salida);return salida.toByteArray();}
 @Test @Transactional(propagation=Propagation.NOT_SUPPORTED)
 void fotoNuevaSoloReemplazaLaAnteriorAlConfirmar()throws Exception{
  var tx=new TransactionTemplate(tm);Long id=tx.execute(st->{var u=usuario(perfil("Foto confirmada"));u.setUsuario("foto"+UUID.randomUUID().toString().replace("-",""));u.setFoto("anterior.png");return usuarios.saveAndFlush(u).getId();});
  var carpeta=java.nio.file.Path.of("target/revision-profunda/usuarios/ID_"+id);java.nio.file.Files.createDirectories(carpeta);var anterior=carpeta.resolve("anterior.png");java.nio.file.Files.write(anterior,png());
  String imagen="data:image/png;base64,"+Base64.getEncoder().encodeToString(png());
  imagenes.guardar(usuarios.findById(id).orElseThrow(),imagen);
  String nombre=usuarios.findById(id).orElseThrow().getFoto();assertNotEquals("anterior.png",nombre);assertFalse(java.nio.file.Files.exists(anterior));assertTrue(java.nio.file.Files.exists(carpeta.resolve(nombre)));
 }
 @Test @Transactional(propagation=Propagation.NOT_SUPPORTED)
 void rollbackTrasPrepararFotoConservaAnteriorYLimpiaNueva()throws Exception{
  var tx=new TransactionTemplate(tm);Long id=tx.execute(st->{var u=usuario(perfil("Foto rollback"));u.setUsuario("foto"+UUID.randomUUID().toString().replace("-",""));u.setFoto("anterior.png");return usuarios.saveAndFlush(u).getId();});
  var carpeta=java.nio.file.Path.of("target/revision-profunda/usuarios/ID_"+id);java.nio.file.Files.createDirectories(carpeta);var anterior=carpeta.resolve("anterior.png");java.nio.file.Files.write(anterior,png());
  String imagen="data:image/png;base64,"+Base64.getEncoder().encodeToString(png());
  assertThrows(IllegalStateException.class,()->tx.execute(st->{imagenes.guardar(usuarios.findById(id).orElseThrow(),imagen);org.springframework.transaction.support.TransactionSynchronizationManager.registerSynchronization(new org.springframework.transaction.support.TransactionSynchronization(){@Override public void beforeCommit(boolean ro){throw new IllegalStateException("Fallo simulado al confirmar");}});return null;}));
  assertEquals("anterior.png",usuarios.findById(id).orElseThrow().getFoto());assertTrue(java.nio.file.Files.exists(anterior));try(var archivos=java.nio.file.Files.list(carpeta)){assertEquals(1,archivos.count());}
 }

 @Test void eliminacionIndividualRespetaPerfilProtegidoYPertenencia()throws Exception{
  var gestor=perfil("Gestor eliminacion");var acceso=permiso(gestor,"Gestión de Perfiles",true,false,true);acceso.setPuedeEliminar(true);permisos.saveAndFlush(acceso);var actor=usuario(gestor);var session=sesion(actor);
  var protegido=perfil("Perfil protegido eliminacion");protegido.setEsSuperAdmin(true);perfiles.saveAndFlush(protegido);var pe=permiso(protegido,"Gestión de Clientes",true,false,false);
  mvc.perform(post("/perfiles/permisos/eliminar/"+pe.getId()).session(session).param("_csrf",OperacionSecurityInterceptor.token(session)).param("perfilId",protegido.getId().toString()));em.flush();em.clear();assertTrue(permisos.findById(pe.getId()).isPresent());
  var normal=perfil("Perfil normal eliminacion");var pn=permiso(normal,"Gestión de Clientes",true,false,false);
  mvc.perform(post("/perfiles/permisos/eliminar/"+pn.getId()).session(session).param("_csrf",OperacionSecurityInterceptor.token(session)).param("perfilId",gestor.getId().toString()));em.flush();em.clear();assertTrue(permisos.findById(pn.getId()).isPresent());
 }
 @Test void marcaDeAdministradorEnFormularioDePerfilNoSeGuarda()throws Exception{
  var rol=perfil("Editor marcado");permiso(rol,"Gestión de Perfiles",true,false,true);var actor=usuario(rol);var session=sesion(actor);
  mvc.perform(post("/perfiles/guardar").session(session).param("_csrf",OperacionSecurityInterceptor.token(session)).param("id",rol.getId().toString()).param("nombre","Editor marcado actualizado").param("esSuperAdmin","true"));em.flush();em.clear();assertFalse(perfiles.findById(rol.getId()).orElseThrow().getEsSuperAdmin());
  assertEquals(403,mvc.perform(get("/clientes/listar").session(session)).andReturn().getResponse().getStatus());
 }
 @Test @Transactional(propagation=Propagation.NOT_SUPPORTED)
 void usuarioNoPuedeMarcarseAdministradorDesdeFormulario()throws Exception{
  var rol=perfil("Editor usuarios");permiso(rol,"Gestión de Usuarios",true,false,true);var actor=usuario(rol);actor.setUsuario("editor"+UUID.randomUUID().toString().replace("-",""));usuarios.saveAndFlush(actor);var session=sesion(actor);
  mvc.perform(post("/usuarios/guardar").session(session).param("_csrf",OperacionSecurityInterceptor.token(session)).param("id",actor.getId().toString()).param("nombre","Nombre editado seguro").param("usuario",actor.getUsuario()).param("perfil.id",rol.getId().toString()).param("esSuperAdmin","true"));assertEquals("Nombre editado seguro",usuarios.findById(actor.getId()).orElseThrow().getNombre());assertFalse(Boolean.TRUE.equals(usuarios.findById(actor.getId()).orElseThrow().getEsSuperAdmin()));
  assertEquals(403,mvc.perform(get("/clientes/listar").session(session)).andReturn().getResponse().getStatus());
 }
 @Test void controlAnonimosYCsrfSonRechazados()throws Exception{
  assertEquals(401,mvc.perform(get("/clientes/listar").accept(MediaType.APPLICATION_JSON)).andReturn().getResponse().getStatus());var p=perfil("Control CSRF revision");var u=usuario(p);assertEquals(403,mvc.perform(post("/clientes/guardar").session(sesion(u))).andReturn().getResponse().getStatus());observar("C1-autenticacion-csrf","Rechazo de anonimos y POST sin CSRF",Map.of("anonimo",401,"sinCsrf",403));
 }
 @Test @Transactional(propagation=Propagation.NOT_SUPPORTED)
 void controlVentasSimultaneasNoVendenDosVecesLaUltimaUnidad()throws Exception{
  var tx=new TransactionTemplate(tm);Long[] ids=tx.execute(st->{var p=perfil("Concurrencia revision");var u=usuario(p);var prod=producto(1);return new Long[]{u.getId(),prod.getId(),series.findByNombreIgnoreCase("Nota de Venta").orElseThrow().getId()};});
  var inicio=new CountDownLatch(1);var listos=new CountDownLatch(2);var pool=Executors.newFixedThreadPool(2);
  java.util.concurrent.Callable<Boolean> comprar=()->{listos.countDown();if(!inicio.await(15,TimeUnit.SECONDS))throw new IllegalStateException("No se inicio la prueba");try{return tx.execute(st->{ventas.registrarVentaCompleta(usuarios.findById(ids[0]).orElseThrow(),ids[2],"","CLIENTE GENERAL","CONTADO",List.of(new com.example.acceso.dto.DetalleVentaDTO(ids[1],1,null)),"NINGUNO",0.0);return true;});}catch(IllegalArgumentException e){return false;}};
  try{var a=pool.submit(comprar);var b=pool.submit(comprar);assertTrue(listos.await(15,TimeUnit.SECONDS));inicio.countDown();int exitos=(a.get(30,TimeUnit.SECONDS)?1:0)+(b.get(30,TimeUnit.SECONDS)?1:0);assertEquals(1,exitos);int stock=productos.findById(ids[1]).orElseThrow().getStock();assertEquals(0,stock);observar("C2-concurrencia-ultima-unidad","Una venta confirmada y existencias cero",Map.of("ventasConfirmadas",exitos,"stock",stock));}finally{pool.shutdownNow();}
 }
}
