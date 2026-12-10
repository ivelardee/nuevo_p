package com.example.acceso.service;
import com.example.acceso.model.*;
import com.example.acceso.repository.*;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import java.util.*;
class ProduccionServiceTest {
 UbicacionInventarioRepository ubicaciones=mock(UbicacionInventarioRepository.class);InventarioUbicacionRepository inventario=mock(InventarioUbicacionRepository.class);ProductoRepository productos=mock(ProductoRepository.class);UsuarioRepository usuarios=mock(UsuarioRepository.class);MovimientoUbicacionRepository movimientos=mock(MovimientoUbicacionRepository.class);CajaService caja=mock(CajaService.class);
 AuditoriaService auditoria=mock(AuditoriaService.class);
 ProduccionService service=new ProduccionService(ubicaciones,inventario,productos,usuarios,movimientos,caja);
 Usuario operador,responsable;Producto producto;UbicacionInventario ubicacion;InventarioUbicacion stock;
 @BeforeEach void preparar(){
  org.springframework.test.util.ReflectionTestUtils.setField(service,"auditoria",auditoria);
  ubicacion=new UbicacionInventario();ubicacion.setId(1L);ubicacion.setTipo(UbicacionInventario.Tipo.SUCURSAL);operador=new Usuario();operador.setId(1L);responsable=new Usuario();responsable.setId(2L);responsable.setUbicacionInventario(ubicacion);
  producto=new Producto();producto.setId(3L);producto.setStock(50);stock=new InventarioUbicacion();stock.setStock(10);
  when(ubicaciones.findAll()).thenReturn(List.of(ubicacion));when(caja.permitida(operador,ubicacion)).thenReturn(true);when(usuarios.findAll()).thenReturn(List.of(responsable));when(productos.findByIdForUpdate(3L)).thenReturn(Optional.of(producto));when(inventario.bloquear(3L,1L)).thenReturn(Optional.of(stock));when(movimientos.save(any())).thenAnswer(i->i.getArgument(0));
 }
 @Test void consumeStockYConservaResponsableYOperador(){MovimientoUbicacion m=service.consumir(operador,1L,3L,2L,4,"Lote A");assertEquals(6,stock.getStock());assertEquals(50,producto.getStock());assertSame(responsable,m.getResponsableProduccion());assertSame(operador,m.getUsuario());assertEquals("PRODUCCION",m.getMotivo());assertEquals(10,m.getStockAnterior());verify(auditoria).registrar(eq(operador),eq("Consumo de produccion registrado"),eq("producto/3/ubicacion/1"),contains("10"),contains("6"));}
 @Test void sincronizaStockGeneralConFuenteDeVentas(){ubicacion.setTipo(UbicacionInventario.Tipo.ALMACEN_GENERAL);service.consumir(operador,1L,3L,2L,4,"");assertEquals(46,producto.getStock());assertEquals(46,stock.getStock());}
 @Test void impideSobreconsumo(){assertThrows(IllegalArgumentException.class,()->service.consumir(operador,1L,3L,2L,11,""));assertEquals(10,stock.getStock());verify(movimientos,never()).save(any());}
 @Test void rechazaCantidadNoPositiva(){assertThrows(IllegalArgumentException.class,()->service.consumir(operador,1L,3L,2L,0,""));}
 @Test void rechazaResponsableInactivo(){responsable.setActivo(false);assertThrows(IllegalArgumentException.class,()->service.consumir(operador,1L,3L,2L,1,""));verify(movimientos,never()).save(any());}
 @Test void rechazaUbicacionAjena(){when(caja.permitida(operador,ubicacion)).thenReturn(false);assertThrows(IllegalArgumentException.class,()->service.consumir(operador,1L,3L,2L,1,""));}
}
