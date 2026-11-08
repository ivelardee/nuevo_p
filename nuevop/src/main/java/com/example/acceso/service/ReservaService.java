package com.example.acceso.service;
import com.example.acceso.model.*;
import com.example.acceso.repository.*;
import jakarta.persistence.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.*;
import java.util.*;
@Service
public class ReservaService {
 @org.springframework.beans.factory.annotation.Autowired private LoteStockRepository lotes;
 @org.springframework.beans.factory.annotation.Value("${app.lotes.enabled:false}") private boolean lotesActivos;
 private final ReservaStockRepository reservas;private final ProductoRepository productos;
 @PersistenceContext private EntityManager em;
 public ReservaService(ReservaStockRepository r,ProductoRepository p){reservas=r;productos=p;}
 private boolean vigente(ReservaStock r){return r.activa && (r.retenida || r.hasta.isAfter(Instant.now()));}
 public int comprometido(Producto p){return Math.toIntExact(reservas.bloquearProducto(p.getId()).stream().filter(this::vigente).mapToLong(r->r.cantidad).sum());}
 public int disponible(Producto p){return disponible(p,null);}
 private int disponible(Producto p,Long pedidoId){long retenido=reservas.bloquearProducto(p.getId()).stream().filter(this::vigente).filter(r->pedidoId==null || !Objects.equals(r.pedido.getId(),pedidoId)).mapToLong(r->r.cantidad).sum();long fisico=p.getStock()==null?0:p.getStock();
 if(lotesActivos){LocalDate hoy=LocalDate.now(ZoneId.of("America/Lima"));fisico=Math.min(fisico,lotes.findByProductoIdAndUbicacionCodigoOrderByVencimientoAscIdAsc(p.getId(),"ALG-001").stream().filter(l->!l.getVencimiento().isBefore(hoy)).mapToLong(LoteStock::getCantidad).sum());}
 return (int)Math.max(0,fisico-retenido);}
 @Transactional public void asegurar(Pedido pedido,boolean retener){
  Map<Long,Integer> cantidades=new TreeMap<>();for(PedidoDetalle d:pedido.getDetalles())cantidades.merge(d.getProducto().getId(),d.getCantidad(),Math::addExact);
  for(var item:cantidades.entrySet()){
   Producto p=productos.findByIdForUpdate(item.getKey()).orElseThrow();em.refresh(p,LockModeType.PESSIMISTIC_WRITE);
   if(!Integer.valueOf(1).equals(p.getEstado()) || disponible(p,pedido.getId())<item.getValue())throw new IllegalArgumentException("No hay disponibilidad para reservar "+p.getNombre()+". Actualiza tu pedido antes de pagar");
   ReservaStock r=reservas.bloquearProducto(p.getId()).stream().filter(x->Objects.equals(x.pedido.getId(),pedido.getId())).findFirst().orElse(null);
   if(r==null){r=new ReservaStock();r.producto=p;r.pedido=pedido;}
   r.cantidad=item.getValue();r.activa=true;r.retenida=retener;r.hasta=Instant.now().plusSeconds(1200);reservas.save(r);
  }
 }
 @Transactional public void liberar(Pedido pedido){
  for(Long id:pedido.getDetalles().stream().map(d->d.getProducto().getId()).distinct().sorted().toList()){
   Producto p=productos.findByIdForUpdate(id).orElseThrow();
   for(ReservaStock r:reservas.bloquearProducto(p.getId()))if(Objects.equals(r.pedido.getId(),pedido.getId())){r.activa=false;r.retenida=false;reservas.save(r);}
  }
 }
}
