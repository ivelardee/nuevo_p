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
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.http.MediaType;
import org.springframework.transaction.annotation.*;
import org.springframework.transaction.support.TransactionTemplate;
import java.util.*;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.mockito.Mockito.*;

/** Regresion de las cuatro incidencias de la revision final. */
@SpringBootTest(classes=AccesoApplication.class,properties={
 "spring.config.location=classpath:/application-e2e.properties",
 "spring.datasource.url=jdbc:h2:mem:revision_final;MODE=MySQL;DB_CLOSE_DELAY=-1",
 "file.upload-dir-usuarios=target/revision-final/usuarios/",
 "file.upload-dir-productos=target/revision-final/productos/",
 "file.home-dir=target/revision-final/contenido"})
@AutoConfigureMockMvc @Transactional
class RevisionFinalRegresionTest {
 @Autowired MockMvc mvc;@Autowired EntityManager em;@Autowired PerfilRepository perfiles;@Autowired UsuarioRepository usuarios;
 @MockitoSpyBean PermisoRepository permisos;@Autowired OpcioRepository opciones;@Autowired ClienteRepository clientes;
 @MockitoSpyBean ProductoRepository productos;
 @Autowired CategoriaRepository categorias;@Autowired ProveedorRepository proveedores;@Autowired UbicacionInventarioRepository ubicaciones;@Autowired InventarioUbicacionRepository inventarios;
 @Autowired CotizacionService cotizaciones;@Autowired CotizacionRepository cotizacionRepo;@Autowired CajaService cajas;@Autowired VentaRepository ventas;@Autowired SerieComprobanteRepository series;
 @Autowired org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder encoder;@Autowired org.springframework.transaction.PlatformTransactionManager tm;@Autowired com.fasterxml.jackson.databind.ObjectMapper json;
 static String archivoEvidencia="target/cuatro-regresion-evidencia.json";
 @Autowired org.springframework.core.env.Environment entorno;
 static final List<Map<String,Object>> evidencia=new java.util.concurrent.CopyOnWriteArrayList<>();
 void observar(String id,String esperado,Object actual){evidencia.add(Map.of("caso",id,"esperado",esperado,"observado",actual));}
 Perfil perfil(String nombre){var p=new Perfil();p.setNombre(nombre);return perfiles.saveAndFlush(p);}
 Usuario usuario(Perfil perfil){var u=new Usuario();u.setNombre("Usuario final");u.setUsuario("final"+UUID.randomUUID().toString().replace("-",""));u.setClave(encoder.encode("Revision123!"));u.setPerfil(perfil);return usuarios.saveAndFlush(u);}
 Permiso permiso(Perfil p,String nombre,boolean crear,boolean editar){var o=opciones.findByNombre(nombre).orElseGet(()->opciones.save(new Opcion(nombre)));var pe=new Permiso();pe.setPerfil(p);pe.setOpcion(o);pe.setPuedeVer(true);pe.setPuedeCrear(crear);pe.setPuedeEditar(editar);return permisos.saveAndFlush(pe);}
 MockHttpSession sesion(Usuario u){var s=new MockHttpSession();s.setAttribute("usuarioLogeado",u);s.setAttribute("misPermisos",new ArrayList<>(permisos.findByPerfil(u.getPerfil())));return s;}
 Producto producto(){var c=new Categoria();c.setNombre("Categoria final");c=categorias.saveAndFlush(c);var prov=new Proveedor();prov.setDocumento("20"+java.util.concurrent.ThreadLocalRandom.current().nextLong(100000000L,1000000000L));prov.setRazonSocial("Proveedor final");prov=proveedores.saveAndFlush(prov);var p=new Producto();p.setNombre("Producto final");p.setPrecio(10.0);p.setStock(10);p.setEstado(1);p.setCategoria(c);p.setProveedor(prov);return productos.saveAndFlush(p);}
 @AfterAll static void guardarEvidencia()throws Exception{var p=java.nio.file.Path.of(archivoEvidencia);java.nio.file.Files.createDirectories(p.getParent());java.nio.file.Files.writeString(p,new com.fasterxml.jackson.databind.ObjectMapper().writerWithDefaultPrettyPrinter().writeValueAsString(evidencia));}

 @Test void cotizacionConservaIdentidadDelCliente()throws Exception{
  var rol=perfil("Solo cotizaciones final");permiso(rol,"Cotizaciones",true,false);var actor=usuario(rol);var s=sesion(actor);var p=producto();var cliente=new Cliente();cliente.setNombre("Nombre original validado");cliente.setDocumento("90000001");cliente=clientes.saveAndFlush(cliente);
  assertEquals(403,mvc.perform(get("/clientes/listar").session(s)).andReturn().getResponse().getStatus());
  var body=Map.of("documentoCliente",cliente.getDocumento(),"nombreCliente","Nombre alterado desde cotizacion","productos",List.of(Map.of("id",p.getId(),"cantidad",1,"precio",10)));
  var r=mvc.perform(post("/cotizaciones/guardar").session(s).header("X-CSRF-TOKEN",OperacionSecurityInterceptor.token(s)).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body))).andReturn().getResponse();
  assertEquals("success",json.readTree(r.getContentAsString()).path("status").asText(),r.getContentAsString());em.flush();em.clear();String nombre=clientes.findById(cliente.getId()).orElseThrow().getNombre();assertEquals("Nombre original validado",nombre);
  assertEquals("Nombre original validado",cotizacionRepo.findById(json.readTree(r.getContentAsString()).path("id").asLong()).orElseThrow().getNombreCliente());
  observar("N1-cliente-cotizacion","Conservar identidad local al cotizar sin permiso de editar clientes",Map.of("consultaClientesHTTP",403,"cotizacion","success","nombreGuardado",nombre));
 }
 @Test @Transactional(propagation=Propagation.NOT_SUPPORTED)
 void perfilConOpcionesInvalidasNoGuardaCambiosParciales()throws Exception{
  var tx=new TransactionTemplate(tm);Long[] ids=tx.execute(st->{var rol=perfil("Editor final");permiso(rol,"Gestión de Perfiles",false,true);var actor=usuario(rol);var objetivo=perfil("Nombre original final");permiso(objetivo,"Gestión de Clientes",false,false);return new Long[]{actor.getId(),objetivo.getId()};});
  var s=sesion(usuarios.findById(ids[0]).orElseThrow());var r=mvc.perform(post("/perfiles/guardar").session(s).param("_csrf",OperacionSecurityInterceptor.token(s)).param("id",ids[1].toString()).param("nombre","Nombre cambiado final").param("opcionesSeleccionadas","-99999")).andReturn();
  assertTrue(r.getFlashMap().containsKey("errorMensaje"));String nombre=perfiles.findById(ids[1]).orElseThrow().getNombre();assertEquals("Nombre original final",nombre);assertEquals(1,permisos.findByPerfil(perfiles.findById(ids[1]).orElseThrow()).size());
  observar("N2-perfil-formulario-parcial","No guardar ninguna parte del formulario si una opcion es invalida",Map.of("HTTP",r.getResponse().getStatus(),"informaError",true,"nombrePersistido",nombre,"permisosAnterioresConservados",true));
 }
 @Test void precioNaNSeRechazaSinGuardar()throws Exception{
  var rol=perfil("Productos final");permiso(rol,"Gestión de Productos",false,true);var actor=usuario(rol);var s=sesion(actor);var p=producto();
  var r=mvc.perform(post("/productos/guardar").session(s).param("_csrf",OperacionSecurityInterceptor.token(s)).param("id",p.getId().toString()).param("nombre",p.getNombre()).param("precio","NaN").param("stock","10").param("stockMinimo","1").param("categoria.id",p.getCategoria().getId().toString()).param("proveedor.id",p.getProveedor().getId().toString())).andReturn();
  assertTrue(r.getFlashMap().containsKey("error"),r.getFlashMap().toString());em.flush();em.clear();double precio=productos.findById(p.getId()).orElseThrow().getPrecio();assertEquals(10.0,precio);
  observar("N3-precio-nan","Rechazar precios no finitos antes de guardar",Map.of("HTTP",r.getResponse().getStatus(),"informaError",true,"precioGuardado",10,"base",entorno.getProperty("spring.jpa.database-platform")));
 }
 @Test void controlPrecioNegativoSeRechazaSinGuardar()throws Exception{
  var rol=perfil("Productos negativos final");permiso(rol,"Gestión de Productos",false,true);var actor=usuario(rol);var s=sesion(actor);var p=producto();
  var r=mvc.perform(post("/productos/guardar").session(s).param("_csrf",OperacionSecurityInterceptor.token(s)).param("id",p.getId().toString()).param("nombre",p.getNombre()).param("precio","-1").param("stock","10").param("stockMinimo","1").param("categoria.id",p.getCategoria().getId().toString()).param("proveedor.id",p.getProveedor().getId().toString())).andReturn();assertTrue(r.getFlashMap().containsKey("error"));em.clear();assertEquals(10.0,productos.findById(p.getId()).orElseThrow().getPrecio());observar("C4-precio-negativo","Rechazar precio negativo y conservar precio original",Map.of("rechazado",true,"precio",10));
 }
 @Test @Transactional(propagation=Propagation.NOT_SUPPORTED)
 void dosSolicitudesSoloConfirmanUnaVentaPorCotizacion()throws Exception{
  var tx=new TransactionTemplate(tm);Long[] ids=tx.execute(st->{
   var admin=perfiles.findByNombreIgnoreCase("Administrador").orElseThrow();var actor=usuario(admin);var trabajador=usuario(admin);trabajador.setTrabajador(true);usuarios.saveAndFlush(trabajador);var p=producto();
   var cajasIds=new ArrayList<Long>();
   for(int n=1;n<=2;n++){var t=new UbicacionInventario();t.setCodigo("FINAL-Q"+n);t.setNombre("Tienda final "+n);t.setTipo(UbicacionInventario.Tipo.SUCURSAL);t=ubicaciones.saveAndFlush(t);var stock=new InventarioUbicacion();stock.setProducto(p);stock.setUbicacion(t);stock.setStock(5);inventarios.saveAndFlush(stock);cajasIds.add(cajas.abrir(actor,t.getId(),trabajador.getId(),"AM",java.math.BigDecimal.ZERO).getId());}
   var cot=cotizaciones.guardar(actor,"","CLIENTE GENERAL",null,null,List.of(new com.example.acceso.dto.DetalleVentaDTO(p.getId(),1,null)));return new Long[]{actor.getId(),p.getId(),cajasIds.get(0),cajasIds.get(1),trabajador.getId(),series.findByNombreIgnoreCase("Nota de Venta").orElseThrow().getId(),cot.getId()};});
  var barrera=new CyclicBarrier(2);
  // Instrumenta el punto posterior a leer la cotizacion y anterior al bloqueo del producto.
  doAnswer(inv->{barrera.await(15,TimeUnit.SECONDS);return em.createQuery("select p from Producto p where p.id = :id",Producto.class).setParameter("id",ids[1]).setLockMode(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE).getResultStream().findFirst();}).when(productos).findByIdForUpdate(ids[1]);
  var pool=Executors.newFixedThreadPool(2);
  java.util.function.Function<Long,Callable<String>> comprar=cajaId->()->{
   var s=sesion(usuarios.findById(ids[0]).orElseThrow());var body=new LinkedHashMap<String,Object>();body.put("cajaSesionId",cajaId);body.put("vendedorId",ids[4]);body.put("serieComprobanteId",ids[5]);body.put("sinCliente",true);body.put("formaPago","CONTADO");body.put("metodoPago","EFECTIVO");body.put("montoRecibido",10);body.put("cotizacionId",ids[6]);body.put("productos",List.of(Map.of("id",ids[1],"cantidad",1,"precio",10)));
   var r=mvc.perform(post("/ventas/guardar").session(s).header("X-CSRF-TOKEN",OperacionSecurityInterceptor.token(s)).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body))).andReturn().getResponse();return json.readTree(r.getContentAsString()).path("status").asText();};
  try{var a=pool.submit(comprar.apply(ids[2]));var b=pool.submit(comprar.apply(ids[3]));var resultados=List.of(a.get(40,TimeUnit.SECONDS),b.get(40,TimeUnit.SECONDS));long cantidad=ventas.findAll().stream().filter(v->ids[6].equals(v.getCotizacionId())).count();assertEquals(List.of("error","success"),resultados.stream().sorted().toList());assertEquals(1,cantidad);assertEquals(9,inventarios.findAll().stream().filter(i->ids[1].equals(i.getProducto().getId())).mapToInt(InventarioUbicacion::getStock).sum());reset(productos);assertEquals("error",comprar.apply(ids[2]).call());assertEquals(1,ventas.findAll().stream().filter(v->ids[6].equals(v.getCotizacionId())).count());observar("N4-cotizacion-doble-conversion","Una cotizacion se convierte como maximo en una venta",Map.of("respuestas",resultados,"ventasDeLaMismaCotizacion",cantidad,"estadoFinal",cotizacionRepo.findById(ids[6]).orElseThrow().getEstado()));}finally{pool.shutdownNow();reset(productos);}
 }
 @Test @Transactional(propagation=Propagation.NOT_SUPPORTED)
 void perfilCompletoSeRevierteSiFallaLaPersistenciaDePermisos()throws Exception{
  var tx=new TransactionTemplate(tm);Long[] ids=tx.execute(st->{var rol=perfil("Editor fallo permisos");permiso(rol,"Gestión de Perfiles",false,true);var actor=usuario(rol);var objetivo=perfil("Perfil intacto");var pe=permiso(objetivo,"Gestión de Clientes",false,false);return new Long[]{actor.getId(),objetivo.getId(),pe.getOpcion().getId()};});
  doThrow(new org.springframework.dao.DataIntegrityViolationException("Fallo simulado de permisos")).when(permisos).saveAllAndFlush(any());
  try{var session=sesion(usuarios.findById(ids[0]).orElseThrow());var r=mvc.perform(post("/perfiles/guardar").session(session).param("_csrf",OperacionSecurityInterceptor.token(session)).param("id",ids[1].toString()).param("nombre","Nombre que no debe guardarse").param("opcionesSeleccionadas",ids[2].toString())).andReturn();assertTrue(r.getFlashMap().containsKey("errorMensaje"));assertEquals("Perfil intacto",perfiles.findById(ids[1]).orElseThrow().getNombre());assertEquals(1,permisos.findByPerfil(perfiles.findById(ids[1]).orElseThrow()).size());}finally{reset(permisos);}
 }
 @Test @Transactional(propagation=Propagation.NOT_SUPPORTED)
 void perfilCompletoValidoGuardaNombreYOpcionesJuntos()throws Exception{
  var tx=new TransactionTemplate(tm);Long[] ids=tx.execute(st->{var rol=perfil("Editor valido");permiso(rol,"Gestión de Perfiles",false,true);var actor=usuario(rol);var objetivo=perfil("Nombre anterior valido");var pe=permiso(objetivo,"Gestión de Clientes",false,false);return new Long[]{actor.getId(),objetivo.getId(),pe.getOpcion().getId()};});
  var session=sesion(usuarios.findById(ids[0]).orElseThrow());var r=mvc.perform(post("/perfiles/guardar").session(session).param("_csrf",OperacionSecurityInterceptor.token(session)).param("id",ids[1].toString()).param("nombre","Nombre actualizado valido").param("opcionesSeleccionadas",ids[2].toString())).andReturn();assertTrue(r.getFlashMap().containsKey("successMensaje"),r.getFlashMap().toString());assertEquals("Nombre actualizado valido",perfiles.findById(ids[1]).orElseThrow().getNombre());var pe=permisos.findByPerfil(perfiles.findById(ids[1]).orElseThrow());assertEquals(1,pe.size());assertEquals(ids[2],pe.getFirst().getOpcion().getId());
 }
 @Test void infinitosSeRechazanEnLaValidacionDeProducto()throws Exception{
  var rol=perfil("Productos infinitos");permiso(rol,"Gestión de Productos",false,true);var actor=usuario(rol);var session=sesion(actor);var p=producto();
  for(String valor:List.of("Infinity","-Infinity")){var r=mvc.perform(post("/productos/guardar").session(session).param("_csrf",OperacionSecurityInterceptor.token(session)).param("id",p.getId().toString()).param("nombre",p.getNombre()).param("precio",valor).param("stock","10").param("stockMinimo","1").param("categoria.id",p.getCategoria().getId().toString()).param("proveedor.id",p.getProveedor().getId().toString())).andReturn();assertTrue(r.getFlashMap().containsKey("error"));}
  em.clear();assertEquals(10.0,productos.findById(p.getId()).orElseThrow().getPrecio());
 }

}
