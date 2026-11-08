package com.example.acceso.service;
import com.example.acceso.model.*;
import com.example.acceso.repository.*;
import org.junit.jupiter.api.*;
import java.math.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class ArqueoCajaServiceTest {
 CajaService cajas=mock(CajaService.class);VentaRepository ventas=mock(VentaRepository.class);MovimientoCajaRepository movimientos=mock(MovimientoCajaRepository.class);AuditoriaService auditoria=mock(AuditoriaService.class);
 ArqueoCajaService servicio=new ArqueoCajaService(cajas,ventas,movimientos,auditoria);Usuario usuario=new Usuario();CajaSesion caja=new CajaSesion();
 @BeforeEach void preparar(){caja.setId(1L);caja.setAbierta(true);caja.setMontoInicial(new BigDecimal("50.00"));when(cajas.validar(usuario,1L)).thenReturn(caja);
  Venta v=new Venta();v.setTotal(100.0);new PagoPresencialService().aplicar(v,List.of(new PagoPresencialService.Aporte("EFECTIVO",new BigDecimal("40"),new BigDecimal("50"),null),new PagoPresencialService.Aporte("YAPE",new BigDecimal("60"),null,null)));when(ventas.findByCajaSesionId(1L)).thenReturn(List.of(v));}
 @Test void arqueoUsaAporteDeEfectivoSinIncluirVueltoNiYape(){var r=servicio.consultar(usuario,1L);assertEquals(new BigDecimal("90.00"),r.esperado());assertEquals(new BigDecimal("60.00"),r.cobros().get("YAPE"));}
 @Test void ingresosYEgresosAfectanElEfectivo(){MovimientoCaja i=new MovimientoCaja();i.setTipo("INGRESO");i.setMonto(new BigDecimal("10"));MovimientoCaja e=new MovimientoCaja();e.setTipo("EGRESO");e.setMonto(new BigDecimal("5"));when(movimientos.findByCajaIdOrderByFechaDesc(1L)).thenReturn(List.of(i,e));assertEquals(new BigDecimal("95.00"),servicio.consultar(usuario,1L).esperado());}
 @Test void cierreExigeMotivoSiHayDiferencia(){assertThrows(IllegalArgumentException.class,()->servicio.cerrar(usuario,1L,new BigDecimal("89"),""));assertTrue(caja.getAbierta());servicio.cerrar(usuario,1L,new BigDecimal("89"),"Falta una moneda");assertFalse(caja.getAbierta());assertEquals(new BigDecimal("-1.00"),caja.getDiferencia());assertNotNull(caja.getFechaCierre());}
 @Test void egresoNoPuedeSuperarEfectivo(){assertThrows(IllegalArgumentException.class,()->servicio.mover(usuario,1L,"EGRESO",new BigDecimal("91"),"Devolucion cliente"));verify(movimientos,never()).save(any());}
}
