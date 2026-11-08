package com.example.acceso.service;
import com.example.acceso.model.*;
import com.fasterxml.jackson.databind.*;
import jakarta.persistence.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import java.math.*;
import java.time.Instant;
import java.util.*;
@Service
public class ReembolsoService {
 @PersistenceContext private EntityManager em;
 private final MercadoPagoClient client;private final TransactionTemplate tx;private final ObjectMapper json;
 private final AuditoriaService auditoria;private final ReservaService reservas;private final boolean enabled;
 public ReembolsoService(MercadoPagoClient c,PlatformTransactionManager m,ObjectMapper j,AuditoriaService a,ReservaService r,@Value("${app.mercadopago.enabled:false}") boolean enabled){client=c;tx=new TransactionTemplate(m);json=j;auditoria=a;reservas=r;this.enabled=enabled;}
 private PagoMercadoPago ultimo(Long id){return em.createQuery("from PagoMercadoPago p where p.pedido.id=:id order by p.creado desc",PagoMercadoPago.class).setParameter("id",id).setMaxResults(1).getResultStream().findFirst().orElseThrow(()->new IllegalArgumentException("El pedido no tiene un pago de Mercado Pago"));}
 public void solicitar(Long id,Usuario usuario,String motivo){
  if(!enabled || !client.configurado())throw new IllegalArgumentException("Mercado Pago no esta configurado");
  if(motivo==null || motivo.trim().length()<5 || motivo.length()>250)throw new IllegalArgumentException("Indica el motivo del reembolso (5 a 250 caracteres)");
  tx.executeWithoutResult(s->{Pedido pedido=em.find(Pedido.class,id,LockModeType.PESSIMISTIC_WRITE);if(pedido==null)throw new IllegalArgumentException("Pedido no encontrado");
   PagoMercadoPago pago=ultimo(id);
   if("REEMBOLSADO".equals(pago.estado))return;
   if(pedido.getVenta()!=null || "ENTREGADO".equals(pedido.getEstado()))throw new IllegalArgumentException("Las ventas entregadas requieren gestionar su devolucion antes del reembolso");
   if(!Set.of("APROBADO","REEMBOLSO_EN_PROCESO").contains(pago.estado) || pago.ordenId==null || pago.produccion!=client.produccion())throw new IllegalArgumentException("Pago o ambiente no apto para reembolso");
   pago.estado="REEMBOLSO_EN_PROCESO";pago.detalle="REEMBOLSO_SOLICITADO";pedido.setEstadoPago("REEMBOLSO_PENDIENTE");
   auditoria.registrar(usuario,"SOLICITAR_REEMBOLSO","pedido/"+id,null,motivo.trim());
  });
  reanudar(id);
 }
 private record Trabajo(String intento,String orden,String vendedor,boolean produccion,BigDecimal importe){}
 private boolean identidad(Trabajo t,JsonNode r){return t.orden().equals(r.path("id").asText()) && t.intento().equals(r.path("external_reference").asText()) && Objects.equals(t.vendedor(),r.path("user_id").asText()) && "PER".equals(r.path("country_code").asText()) && (r.path("currency").isMissingNode() || "PEN".equals(r.path("currency").asText())) && r.path("live_mode").asBoolean(false)==t.produccion() && MercadoPagoService.importeIgual(t.importe(),r.path("total_amount"));}
 static boolean confirmado(String orden,BigDecimal importe,JsonNode r){
  if(!orden.equals(r.path("id").asText()) || !("refunded".equals(r.path("status").asText()) || "refunded".equals(r.path("status_detail").asText())))return false;
  BigDecimal suma=BigDecimal.ZERO;
  for(JsonNode refund:r.path("transactions").path("refunds")){
   if(!"processed".equals(refund.path("status").asText()))continue;
   try{suma=suma.add(new BigDecimal(refund.path("amount").asText()));}catch(NumberFormatException ex){return false;}
  }
  return suma.compareTo(importe)==0;
 }
 void reanudar(Long id){
  Trabajo trabajo=tx.execute(s->{Pedido pedido=em.find(Pedido.class,id,LockModeType.PESSIMISTIC_WRITE);if(pedido==null)return null;PagoMercadoPago p=ultimo(id);
   if(!"REEMBOLSO_EN_PROCESO".equals(p.estado) || p.siguienteConsulta!=null && p.siguienteConsulta.isAfter(Instant.now()))return null;
   p.siguienteConsulta=Instant.now().plusSeconds(30);return new Trabajo(p.id,p.ordenId,p.vendedorId,p.produccion,p.importe);});
  if(trabajo==null)return;
  try{
   JsonNode orden=client.consultar(trabajo.orden());
   if(!identidad(trabajo,orden))throw new IllegalArgumentException("La orden no coincide con el pago registrado");
   JsonNode respuesta=orden;
   if(!confirmado(trabajo.orden(),trabajo.importe(),orden)){
    String transaccion=orden.path("transactions").path("payments").path(0).path("id").asText();
    if(!transaccion.matches("[A-Za-z0-9_-]{1,80}"))throw new IllegalArgumentException("No se pudo identificar la transaccion para reembolsar");
    String solicitud=json.writeValueAsString(Map.of("transactions",List.of(Map.of("id",transaccion))));
    respuesta=client.reembolsar(trabajo.orden(),trabajo.intento()+"-refund",solicitud);
   }
   boolean confirmado=confirmado(trabajo.orden(),trabajo.importe(),respuesta);
   tx.executeWithoutResult(s->{Pedido pedido=em.find(Pedido.class,id,LockModeType.PESSIMISTIC_WRITE);PagoMercadoPago p=em.find(PagoMercadoPago.class,trabajo.intento());
    if(!"REEMBOLSO_EN_PROCESO".equals(p.estado))return;
    if(confirmado){p.estado="REEMBOLSADO";p.detalle="REEMBOLSO_CONFIRMADO";pedido.setEstadoPago("REEMBOLSADO");pedido.setEstado("CANCELADO");reservas.liberar(pedido);auditoria.registrar(null,"REEMBOLSO_CONFIRMADO","pedido/"+id,null,p.importe.toPlainString());}
    else p.detalle="VERIFICANDO_REEMBOLSO";
    p.actualizado=Instant.now();
   });
  }catch(Exception ex){tx.executeWithoutResult(s->{em.find(Pedido.class,id,LockModeType.PESSIMISTIC_WRITE);PagoMercadoPago p=em.find(PagoMercadoPago.class,trabajo.intento());if(p!=null && "REEMBOLSO_EN_PROCESO".equals(p.estado))p.detalle="VERIFICANDO_REEMBOLSO";});org.slf4j.LoggerFactory.getLogger(getClass()).warn("Reembolso del pedido {} pendiente de confirmar; se conserva su clave de idempotencia",id);}
 }
 @Scheduled(fixedDelayString="${app.mercadopago.reconcile-delay-ms:31000}",initialDelay=31000)
 public void reconciliar(){if(!enabled || !client.configurado())return;List<Long> ids=tx.execute(s->em.createQuery("select p.pedido.id from PagoMercadoPago p where p.estado='REEMBOLSO_EN_PROCESO' and (p.siguienteConsulta is null or p.siguienteConsulta<=:ahora)",Long.class).setParameter("ahora",Instant.now()).setMaxResults(20).getResultList());for(Long id:ids)try{reanudar(id);}catch(RuntimeException ex){org.slf4j.LoggerFactory.getLogger(getClass()).warn("Reembolso {} pendiente de revision",id);}}
}
