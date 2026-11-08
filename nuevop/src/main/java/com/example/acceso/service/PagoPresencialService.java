package com.example.acceso.service;
import com.example.acceso.model.*;
import com.example.acceso.util.MetodoPagoUtil;
import org.springframework.stereotype.Service;
import java.math.*;
import java.util.*;
@Service
public class PagoPresencialService {
 public record Aporte(String metodo, BigDecimal monto, BigDecimal recibido, String referencia) {}
 public static BigDecimal dinero(BigDecimal valor) {
  if(valor==null || valor.signum()<0 || valor.compareTo(new BigDecimal("9999999999.99"))>0)
   throw new IllegalArgumentException("Importe de pago invalido");
  try{return valor.setScale(2,RoundingMode.UNNECESSARY);}
  catch(ArithmeticException ex){throw new IllegalArgumentException("Usa como maximo dos decimales");}
 }
 public void aplicar(Venta venta, List<Aporte> aportes) {
  if(aportes==null || aportes.isEmpty() || aportes.size()>5) throw new IllegalArgumentException("Registra entre uno y cinco medios de pago");
  BigDecimal total=BigDecimal.valueOf(venta.getTotal()).setScale(2,RoundingMode.HALF_UP);
  BigDecimal suma=BigDecimal.ZERO, recibidoTotal=BigDecimal.ZERO, vuelto=BigDecimal.ZERO;
  Set<String> metodos=new HashSet<>(); List<VentaPago> nuevos=new ArrayList<>();
  for(Aporte aporte:aportes) {
   if(aporte==null) throw new IllegalArgumentException("Pago invalido");
   String metodo=MetodoPagoUtil.validar(aporte.metodo());
   if(!metodos.add(metodo)) throw new IllegalArgumentException("Agrupa los importes del mismo medio de pago");
   BigDecimal monto=dinero(aporte.monto());
   if(monto.signum()<=0) throw new IllegalArgumentException("Cada aporte debe ser mayor a cero");
   BigDecimal recibido=aporte.recibido()==null?monto:dinero(aporte.recibido());
   if("EFECTIVO".equals(metodo)) {
    if(recibido.compareTo(monto)<0) throw new IllegalArgumentException("El efectivo recibido es insuficiente");
    vuelto=vuelto.add(recibido.subtract(monto));
   } else if(recibido.compareTo(monto)!=0) throw new IllegalArgumentException("Solo el efectivo permite vuelto");
   String ref=aporte.referencia()==null?null:aporte.referencia().trim();
   if(ref!=null && ref.length()>100) throw new IllegalArgumentException("Referencia demasiado larga");
   VentaPago pago=new VentaPago(); pago.setVenta(venta); pago.setMetodo(metodo); pago.setMonto(monto);
   pago.setRecibido(recibido); pago.setReferencia(ref); nuevos.add(pago);
   suma=suma.add(monto); recibidoTotal=recibidoTotal.add(recibido);
  }
  if(suma.compareTo(total)!=0) throw new IllegalArgumentException("Los pagos deben sumar exactamente S/ "+total.toPlainString());
  venta.getPagos().clear(); venta.getPagos().addAll(nuevos);
  venta.setMetodoPago(nuevos.size()>1?"MIXTO":nuevos.getFirst().getMetodo());
  venta.setMontoRecibido(recibidoTotal.doubleValue()); venta.setVuelto(vuelto.doubleValue());
 }
 public List<Aporte> desdeSolicitud(Map<String,Object> datos, double total) {
  Object raw=datos.get("pagos");
  if(raw!=null) {
   if(!(raw instanceof List<?> lista)) throw new IllegalArgumentException("Formato de pagos invalido");
   List<Aporte> aportes=new ArrayList<>();
   for(Object item:lista) {
    if(!(item instanceof Map<?,?> m)) throw new IllegalArgumentException("Detalle de pago invalido");
    aportes.add(new Aporte(Objects.toString(m.get("metodo"),""),decimal(m.get("monto")),decimal(m.get("recibido")),Objects.toString(m.get("referencia"),null)));
   }
   return aportes;
  }
  return List.of(new Aporte(Objects.toString(datos.get("metodoPago"),""),BigDecimal.valueOf(total).setScale(2,RoundingMode.HALF_UP),decimal(datos.get("montoRecibido")),null));
 }
 private BigDecimal decimal(Object valor) {
  try{return valor==null?null:new BigDecimal(valor.toString());}
  catch(NumberFormatException ex){throw new IllegalArgumentException("Importe de pago invalido");}
 }
}
