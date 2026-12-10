package com.example.acceso.controller;
import com.example.acceso.model.*;
import com.example.acceso.repository.*;
import com.example.acceso.service.CajaService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.test.context.*;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.MediaType;
import java.nio.file.Path;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
@SpringBootTest(properties={"spring.config.import=","spring.datasource.url=jdbc:h2:mem:operacionweb;DB_CLOSE_DELAY=-1","spring.datasource.driver-class-name=org.h2.Driver","spring.datasource.username=sa","spring.datasource.password=","spring.jpa.database-platform=org.hibernate.dialect.H2Dialect","spring.jpa.hibernate.ddl-auto=create-drop","spring.mail.host=localhost","app.lotes.enabled=false","app.mercadopago.enabled=false","app.admin.initial-password="})
@AutoConfigureMockMvc
@Transactional
class OperacionWebTest {
 @org.junit.jupiter.api.io.TempDir static Path temporal;
 @DynamicPropertySource static void rutas(DynamicPropertyRegistry r){for(String campo:new String[]{"usuarios","productos","slider","logo"})r.add("file.upload-dir-"+campo,()->temporal.resolve(campo).toString()+"/");r.add("file.home-dir",()->temporal.resolve("contenido").toString());}
 @Autowired MockMvc mvc;@Autowired EntityManager em;@Autowired CajaService cajas;@Autowired SerieComprobanteRepository series;@Autowired VentaRepository ventas;
 MockHttpSession sesion;Usuario usuario;
 @BeforeEach void preparar(){Perfil perfil=new Perfil();perfil.setNombre("administrador");perfil.setEsSuperAdmin(true);em.persist(perfil);var opcion=em.createQuery("select o from Opcion o where o.nombre = :nombre",Opcion.class).setParameter("nombre","Nueva Venta").getSingleResult();var permiso=new Permiso();permiso.setPerfil(perfil);permiso.setOpcion(opcion);permiso.setPuedeVer(true);permiso.setPuedeCrear(true);em.persist(permiso);usuario=new Usuario();usuario.setNombre("Operador");usuario.setUsuario("prueba-web");usuario.setClave("hash");usuario.setPerfil(perfil);usuario.setTrabajador(true);em.persist(usuario);em.flush();sesion=new MockHttpSession();sesion.setAttribute("usuarioLogeado",usuario);}
 @Test void primerAccesoAdministrativoExigeLoginSinErroresDePlantilla() throws Exception {
  for(String ruta : new String[]{"/productos/listar", "/categorias/listar", "/usuarios/listar", "/perfiles/listar", "/pedidos", "/configuracion/gestion", "/verificacion-pagos"}) {
   mvc.perform(get(ruta).accept(MediaType.TEXT_HTML)).andExpect(status().isFound()).andExpect(redirectedUrl("/login"));
   mvc.perform(get(ruta).accept(MediaType.APPLICATION_JSON)).andExpect(status().isUnauthorized());
  }
  mvc.perform(get("/login").accept(MediaType.TEXT_HTML)).andExpect(status().isOk()).andExpect(view().name("login"));
  mvc.perform(get("/").accept(MediaType.TEXT_HTML)).andExpect(redirectedUrl("/inicio"));
  mvc.perform(get("/inicio")).andExpect(status().isOk());
  mvc.perform(get("/catalogo")).andExpect(status().isOk());
 }
 @Test void panelYPagoSeRenderizanConSeguridadYMixto()throws Exception {
  mvc.perform(get("/operacion")).andExpect(status().isUnauthorized());
  String html=mvc.perform(get("/operacion").session(sesion)).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
  assertTrue(html.contains("Conteo fisico"));assertTrue(html.contains("app-csrf"));
  String pago=mvc.perform(get("/ventas/pago").session(sesion)).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();assertTrue(pago.contains("pagoMixtoBox"));assertTrue(pago.contains("MIXTO"));
 }
 @Test void registraVentaMixtaYExigeCsrfParaCerrar()throws Exception {
  UbicacionInventario tienda=new UbicacionInventario();tienda.setCodigo("TEST-WEB");tienda.setNombre("Tienda de prueba");tienda.setTipo(UbicacionInventario.Tipo.SUCURSAL);em.persist(tienda);usuario.setUbicacionInventario(tienda);
  Producto producto=new Producto();producto.setNombre("Producto");producto.setPrecio(10.0);producto.setStock(0);producto.setCategoria(null);producto.setProveedor(null);em.persist(producto);
  InventarioUbicacion inv=new InventarioUbicacion();inv.setProducto(producto);inv.setUbicacion(tienda);inv.setStock(10);em.persist(inv);em.flush();
  CajaSesion caja=cajas.abrir(usuario,tienda.getId(),usuario.getId(),"AM",new BigDecimal("50"));
  SerieComprobante serie=series.findByNombreIgnoreCase("Nota de Venta").orElseThrow();
  mvc.perform(get("/ventas/pago").session(sesion)).andExpect(status().isOk());String token=sesion.getAttribute("appCsrf").toString();
  String body="""
   {"cajaSesionId":%d,"vendedorId":%d,"serieComprobanteId":%d,"sinCliente":true,"formaPago":"CONTADO","metodoPago":"MIXTO","productos":[{"id":%d,"cantidad":10,"precio":1}],"total":1,"pagos":[{"metodo":"EFECTIVO","monto":"40","recibido":"50"},{"metodo":"YAPE","monto":"60"}]}
   """.formatted(caja.getId(),usuario.getId(),serie.getId(),producto.getId());
  mvc.perform(post("/ventas/guardar").session(sesion).header("X-CSRF-TOKEN",token).contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("success"));
  em.flush();Venta venta=ventas.findByCajaSesionId(caja.getId()).getFirst();assertEquals(100.0,venta.getTotal());assertEquals(2,venta.getPagos().size());assertEquals(0,inv.getStock());
  mvc.perform(post("/ventas/caja/"+caja.getId()+"/cerrar").session(sesion).contentType(MediaType.APPLICATION_JSON).content("{\"contado\":90}")).andExpect(status().isForbidden());
  mvc.perform(post("/ventas/caja/"+caja.getId()+"/cerrar").session(sesion).header("X-CSRF-TOKEN",token).contentType(MediaType.APPLICATION_JSON).content("{\"contado\":90}")).andExpect(status().isOk());
  assertFalse(caja.getAbierta());assertEquals(new BigDecimal("0.00"),caja.getDiferencia());
 }

 @Test void historialPermiteCajasCerradasYDescargaExcelRespetandoSede()throws Exception {
  var propia=new UbicacionInventario();propia.setCodigo("HIST-PROPIA");propia.setNombre("Sede propia historial");propia.setTipo(UbicacionInventario.Tipo.SUCURSAL);em.persist(propia);
  var ajena=new UbicacionInventario();ajena.setCodigo("HIST-AJENA");ajena.setNombre("Sede ajena historial");ajena.setTipo(UbicacionInventario.Tipo.SUCURSAL);em.persist(ajena);
  CajaSesion caja=historiaCaja(propia);CajaSesion otra=historiaCaja(ajena);em.flush();
  mvc.perform(get("/ventas/caja/historial")).andExpect(status().isUnauthorized());
  mvc.perform(get("/ventas/caja/historial/"+caja.getId()+"/pdf")).andExpect(status().isUnauthorized());
  mvc.perform(get("/ventas/caja/historial/"+caja.getId()+"/pdf").session(sesion)).andExpect(status().isOk()).andExpect(content().contentType(MediaType.APPLICATION_PDF)).andExpect(header().string("Content-Disposition",org.hamcrest.Matchers.containsString("attachment;"))).andExpect(header().string("Cache-Control","no-store")).andExpect(result->assertTrue(new String(result.getResponse().getContentAsByteArray(),java.nio.charset.StandardCharsets.ISO_8859_1).startsWith("%PDF-")));
  mvc.perform(get("/ventas/caja/historial").session(sesion).param("abierta","false").param("tiendaId",propia.getId().toString())).andExpect(status().isOk());
  String detalle=mvc.perform(get("/ventas/caja/historial/"+caja.getId()).session(sesion)).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();assertTrue(detalle.contains("/ventas/caja/historial/"+caja.getId()+"/excel"));
  mvc.perform(get("/ventas/caja/historial/"+caja.getId()+"/excel").session(sesion)).andExpect(status().isOk()).andExpect(header().string("Content-Type","application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
  usuario.setCuentaSucursal(true);usuario.setUbicacionInventario(propia);
  mvc.perform(get("/ventas/caja/historial/"+otra.getId()+"/pdf").session(sesion)).andExpect(status().isForbidden());
  mvc.perform(get("/ventas/caja/historial/"+otra.getId()+"/excel").session(sesion)).andExpect(status().isForbidden());
  String listado=mvc.perform(get("/ventas/caja/historial").session(sesion)).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();assertTrue(listado.contains("Sede propia historial"));assertFalse(listado.contains("Sede ajena historial"));
 }
 private CajaSesion historiaCaja(UbicacionInventario tienda){CajaSesion c=new CajaSesion();c.setTienda(tienda);c.setCajero(usuario);c.setOperador(usuario);c.setFecha(java.time.LocalDate.of(2026,11,7));c.setTurno("AM");c.setMontoInicial(new BigDecimal("10"));c.setAbierta(false);em.persist(c);return c;}
}
