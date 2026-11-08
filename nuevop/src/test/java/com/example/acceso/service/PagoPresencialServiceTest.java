package com.example.acceso.service;
import com.example.acceso.model.*;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
class PagoPresencialServiceTest {
 PagoPresencialService servicio=new PagoPresencialService();
 Venta venta(double total){Venta v=new Venta();v.setTotal(total);return v;}
 PagoPresencialService.Aporte aporte(String metodo,String monto,String recibido){return new PagoPresencialService.Aporte(metodo,new BigDecimal(monto),recibido==null?null:new BigDecimal(recibido),null);}
 @Test void efectivoMasYapeConVuelto(){Venta v=venta(100);servicio.aplicar(v,List.of(aporte("EFECTIVO","40","50"),aporte("YAPE","60",null)));assertEquals("MIXTO",v.getMetodoPago());assertEquals(2,v.getPagos().size());assertEquals(110.0,v.getMontoRecibido());assertEquals(10.0,v.getVuelto());assertEquals(new BigDecimal("40.00"),v.getPagos().getFirst().getMonto());}
 @Test void dosMediosDigitalesSinEfectivo(){Venta v=venta(25.5);servicio.aplicar(v,List.of(aporte("YAPE","20",null),aporte("TARJETA","5.50",null)));assertEquals("MIXTO",v.getMetodoPago());assertEquals(0.0,v.getVuelto());}
 @Test void faltanteOExcesoNoGeneranPagos(){for(String monto:List.of("59.99","60.01")){Venta v=venta(100);assertThrows(IllegalArgumentException.class,()->servicio.aplicar(v,List.of(aporte("EFECTIVO","40",null),aporte("YAPE",monto,null))));assertTrue(v.getPagos().isEmpty());}}
 @Test void rechazaNegativosRepetidosYDecimalesInvalidos(){for(var lista:List.of(List.of(aporte("EFECTIVO","-1",null)),List.of(aporte("YAPE","50",null),aporte("YAPE","50",null)),List.of(aporte("EFECTIVO","100.001",null))))assertThrows(IllegalArgumentException.class,()->servicio.aplicar(venta(100),lista));}
 @Test void vueltoSoloEnEfectivo(){assertThrows(IllegalArgumentException.class,()->servicio.aplicar(venta(100),List.of(aporte("YAPE","100","110"))));assertThrows(IllegalArgumentException.class,()->servicio.aplicar(venta(100),List.of(aporte("EFECTIVO","100","99"))));}
 @Test void solicitudNoPuedeForzarTotalDelNavegador(){Venta v=venta(100);var aportes=servicio.desdeSolicitud(Map.of("total",1,"pagos",List.of(Map.of("metodo","YAPE","monto","1"))),v.getTotal());assertThrows(IllegalArgumentException.class,()->servicio.aplicar(v,aportes));}
 @Test void conservaPagoSimpleAnterior(){Venta v=venta(35.50);servicio.aplicar(v,servicio.desdeSolicitud(Map.of("metodoPago","EFECTIVO","montoRecibido",50),v.getTotal()));assertEquals("EFECTIVO",v.getMetodoPago());assertEquals(14.50,v.getVuelto());}
}
