package com.example.acceso.service;
import com.example.acceso.model.*;
import com.example.acceso.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.*;
import java.time.LocalDateTime;
import java.util.*;
@Service
public class ArqueoCajaService {
 private final CajaService cajas; private final VentaRepository ventas;
 private final MovimientoCajaRepository movimientos; private final AuditoriaService auditoria;
 public ArqueoCajaService(CajaService c,VentaRepository v,MovimientoCajaRepository m,AuditoriaService a){cajas=c;ventas=v;movimientos=m;auditoria=a;}
 public record Resumen(BigDecimal inicial,Map<String,BigDecimal> cobros,BigDecimal ingresos,BigDecimal egresos,BigDecimal esperado) {}
 @Transactional public Resumen consultar(Usuario usuario,Long id){return resumen(cajas.validar(usuario,id));}
 Resumen resumen(CajaSesion caja) {
  Map<String,BigDecimal> cobros=new TreeMap<>();
  for(Venta venta:ventas.findByCajaSesionId(caja.getId())) {
   if(!venta.getPagos().isEmpty()) for(VentaPago pago:venta.getPagos())cobros.merge(pago.getMetodo(),pago.getMonto(),BigDecimal::add);
   else {
    if("MIXTO".equals(venta.getMetodoPago()))throw new IllegalArgumentException("Hay una venta mixta sin desglose. Revisa el registro antes del cierre");
    if(venta.getMetodoPago()==null)throw new IllegalArgumentException("Hay ventas sin medio de pago registrado. Regulariza antes del cierre");
    cobros.merge(venta.getMetodoPago(),BigDecimal.valueOf(venta.getTotal()).setScale(2,RoundingMode.HALF_UP),BigDecimal::add);
   }
  }
  BigDecimal ingresos=BigDecimal.ZERO,egresos=BigDecimal.ZERO;
  for(MovimientoCaja m:movimientos.findByCajaIdOrderByFechaDesc(caja.getId())) {
   if("INGRESO".equals(m.getTipo()))ingresos=ingresos.add(m.getMonto());else egresos=egresos.add(m.getMonto());
  }
  BigDecimal esperado=caja.getMontoInicial().add(cobros.getOrDefault("EFECTIVO",BigDecimal.ZERO)).add(ingresos).subtract(egresos);
  return new Resumen(caja.getMontoInicial(),cobros,ingresos,egresos,esperado);
 }
 @Transactional public MovimientoCaja mover(Usuario usuario,Long id,String tipo,BigDecimal monto,String motivo) {
  CajaSesion caja=cajas.validar(usuario,id);
  if(!Set.of("INGRESO","EGRESO").contains(Objects.toString(tipo,"")))throw new IllegalArgumentException("Tipo de movimiento invalido");
  monto=PagoPresencialService.dinero(monto);
  if(monto.signum()<=0 || motivo==null || motivo.trim().length()<5 || motivo.length()>250)throw new IllegalArgumentException("Ingresa un monto positivo y un motivo de 5 a 250 caracteres");
  if("EGRESO".equals(tipo) && resumen(caja).esperado().compareTo(monto)<0)throw new IllegalArgumentException("El egreso supera el efectivo disponible");
  MovimientoCaja m=new MovimientoCaja();m.setCaja(caja);m.setUsuario(usuario);m.setTipo(tipo);m.setMonto(monto);m.setMotivo(motivo.trim());
  movimientos.save(m);auditoria.registrar(usuario,"Movimiento de caja registrado","caja/"+id,null,tipo+" "+monto+" "+motivo);return m;
 }
 @Transactional public Resumen cerrar(Usuario usuario,Long id,BigDecimal contado,String observacion) {
  CajaSesion caja=cajas.validar(usuario,id); contado=PagoPresencialService.dinero(contado);
  Resumen r=resumen(caja);BigDecimal diferencia=contado.subtract(r.esperado());
  if(observacion!=null && observacion.length()>250)throw new IllegalArgumentException("Observacion demasiado larga");
  if(diferencia.signum()!=0 && (observacion==null || observacion.trim().length()<5))throw new IllegalArgumentException("Explica la diferencia de caja (minimo 5 caracteres)");
  caja.setEfectivoEsperado(r.esperado());caja.setEfectivoContado(contado);caja.setDiferencia(diferencia);
  caja.setObservacionCierre(observacion);caja.setFechaCierre(LocalDateTime.now());caja.setAbierta(false);
  auditoria.registrar(usuario,"Caja cerrada","caja/"+id,r.esperado().toPlainString(),"contado="+contado+" diferencia="+diferencia);
  return r;
 }
}
