package com.example.acceso.service;
import com.example.acceso.model.*;
import com.example.acceso.repository.*;
import jakarta.persistence.*;
import org.junit.jupiter.api.*;
import java.math.BigDecimal;
import java.util.*;
import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;
class CajaServiceTest {
 CajaSesionRepository cajas=mock(CajaSesionRepository.class); UsuarioRepository usuarios=mock(UsuarioRepository.class);
 UbicacionInventarioRepository tiendas=mock(UbicacionInventarioRepository.class); EntityManager em=mock(EntityManager.class);
 CajaService service=new CajaService(cajas,usuarios,tiendas,em);
 UbicacionInventario tienda; Usuario operador; Usuario vendedor;
 @BeforeEach void setup() {
  tienda=new UbicacionInventario();tienda.setId(1L);tienda.setCodigo("MUSAS");tienda.setTipo(UbicacionInventario.Tipo.SUCURSAL);
  operador=new Usuario();operador.setTrabajador(true);operador.setId(2L);operador.setUbicacionInventario(tienda);
  vendedor=new Usuario();vendedor.setTrabajador(true);vendedor.setId(3L);vendedor.setUbicacionInventario(tienda);
  when(em.find(UbicacionInventario.class,1L,LockModeType.PESSIMISTIC_WRITE)).thenReturn(tienda);
  when(usuarios.findAll()).thenReturn(List.of(operador,vendedor));
  when(cajas.save(any())).thenAnswer(i->i.getArgument(0));
 }
 @Test void aperturaConMontoCeroYTurnoValido() { CajaSesion c=service.abrir(operador,1L,2L,"AM",BigDecimal.ZERO);assertSame(operador,c.getCajero());assertTrue(c.getAbierta()); }
 @Test void rechazaOtraCajaEnLaMismaTienda() { when(cajas.existsByTiendaIdAndAbiertaTrue(1L)).thenReturn(true);assertThrows(IllegalArgumentException.class,()->service.abrir(operador,1L,2L,"AM",BigDecimal.ZERO)); }
 @Test void rechazaMontoNegativoYTurnoInvalido() { assertThrows(IllegalArgumentException.class,()->service.abrir(operador,1L,2L,"AM",new BigDecimal("-1")));assertThrows(IllegalArgumentException.class,()->service.abrir(operador,1L,2L,"NOCHE",BigDecimal.ZERO)); }
 @Test void standSiempreAtribuyeAlCajero() { tienda.setCodigo("STAND-03");CajaSesion c=service.abrir(operador,1L,2L,"AM",BigDecimal.ZERO);assertSame(operador,service.vendedor(c,3L)); }
 @Test void tiendaExigeVendedorActivo() {CajaSesion c=service.abrir(operador,1L,2L,"PM",BigDecimal.ZERO);assertSame(vendedor,service.vendedor(c,3L));assertThrows(IllegalArgumentException.class,()->service.vendedor(c,null));vendedor.setActivo(false);assertThrows(IllegalArgumentException.class,()->service.vendedor(c,3L));}
 @Test void rechazaCajaAjenaOCerrada() { CajaSesion c=service.abrir(operador,1L,2L,"AM",BigDecimal.ZERO);when(cajas.bloquear(4L)).thenReturn(Optional.of(c));assertThrows(IllegalArgumentException.class,()->service.validar(vendedor,4L));c.setAbierta(false);assertThrows(IllegalArgumentException.class,()->service.validar(operador,4L)); }

 @Test void trabajadorSinSedePuedeSerResponsableYVendedor() {
  vendedor.setUbicacionInventario(null);
  CajaSesion c=service.abrir(operador,1L,3L,"AM",BigDecimal.ZERO);
  assertSame(vendedor,c.getCajero());assertSame(vendedor,service.vendedor(c,3L));
 }
 @Test void listaCompartidaIncluyeOtraSedeYExcluyeInactivosYCuentasSucursal() {
  UbicacionInventario otra=new UbicacionInventario();otra.setId(10L);vendedor.setUbicacionInventario(otra);
  assertTrue(service.personal(1L).contains(vendedor));
  vendedor.setActivo(false);assertFalse(service.personal(1L).contains(vendedor));
  vendedor.setActivo(true);vendedor.setCuentaSucursal(true);assertFalse(service.personal(1L).contains(vendedor));
 }
}
