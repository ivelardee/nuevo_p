package com.example.acceso.service;
import com.example.acceso.model.*;
import com.example.acceso.repository.*;
import org.junit.jupiter.api.Test;
import java.time.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class LoteServiceTest {
 LoteStockRepository lotes=mock(LoteStockRepository.class);MovimientoLoteRepository movimientos=mock(MovimientoLoteRepository.class);
 LoteService servicio=new LoteService(lotes,movimientos,mock(UbicacionInventarioRepository.class),mock(ProductoRepository.class),mock(InventarioUbicacionRepository.class),mock(AuditoriaService.class),true);
 Producto p=new Producto();UbicacionInventario u=new UbicacionInventario();
 LoteStock lote(int cantidad,int dias){LoteStock l=new LoteStock();l.setProducto(p);l.setUbicacion(u);l.setCantidad(cantidad);l.setCodigo("L"+dias);l.setVencimiento(LocalDate.now(ZoneId.of("America/Lima")).plusDays(dias));return l;}
 @Test void consumePrimeroElLoteMasProximoSinUsarVencidos(){var vencido=lote(10,-1);var proximo=lote(2,1);var posterior=lote(5,10);when(lotes.findByProductoIdAndUbicacionIdOrderByVencimientoAscIdAsc(null,null)).thenReturn(List.of(vencido,proximo,posterior));servicio.salida(p,u,4,new Venta(),"VENTA");assertEquals(10,vencido.getCantidad());assertEquals(0,proximo.getCantidad());assertEquals(3,posterior.getCantidad());verify(movimientos,times(2)).save(any());}
 @Test void insuficienciaDeLotesNoModificaCantidades(){var proximo=lote(2,1);when(lotes.findByProductoIdAndUbicacionIdOrderByVencimientoAscIdAsc(null,null)).thenReturn(List.of(proximo));assertThrows(IllegalArgumentException.class,()->servicio.salida(p,u,3,null,"VENTA"));assertEquals(2,proximo.getCantidad());verifyNoInteractions(movimientos);}
 @Test void mermaPermiteRetirarLotesVencidos(){var vencido=lote(2,-1);when(lotes.findByProductoIdAndUbicacionIdOrderByVencimientoAscIdAsc(null,null)).thenReturn(List.of(vencido));servicio.salida(p,u,2,null,"DANIO");assertEquals(0,vencido.getCantidad());}
 @Test void devolucionReponeElLoteOriginalYLimitaLoDevuelto(){Venta v=new Venta();v.setId(1L);var l=lote(0,1);MovimientoLote m=new MovimientoLote();m.lote=l;m.cantidad=2;when(movimientos.findByVentaIdAndLoteProductoIdAndTipoOrderByIdAsc(1L,null,"SALIDA")).thenReturn(List.of(m));servicio.devolver(v,p,1);assertEquals(1,l.getCantidad());assertEquals(1,m.devuelto);assertThrows(IllegalArgumentException.class,()->servicio.devolver(v,p,2));assertEquals(1,l.getCantidad());}
}
