package com.example.acceso.service;
import com.example.acceso.model.*;
import com.example.acceso.repository.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.*;
import java.util.*;
@Service
public class LoteService {
 @org.springframework.beans.factory.annotation.Autowired(required=false) private ReservaService reservas;
 @org.springframework.beans.factory.annotation.Autowired private MovimientoUbicacionRepository kardex;
 private final LoteStockRepository lotes; private final MovimientoLoteRepository movimientos;
 private final UbicacionInventarioRepository ubicaciones; private final ProductoRepository productos;
 private final InventarioUbicacionRepository inventarios; private final AuditoriaService auditoria;
 private final boolean activo;
 public LoteService(LoteStockRepository l,MovimientoLoteRepository m,UbicacionInventarioRepository u,ProductoRepository p,InventarioUbicacionRepository i,AuditoriaService a,@Value("${app.lotes.enabled:false}") boolean activo){lotes=l;movimientos=m;ubicaciones=u;productos=p;inventarios=i;auditoria=a;this.activo=activo;}
 public boolean activo(){return activo;}
 private UbicacionInventario ubicacion(UbicacionInventario u){return u!=null?u:ubicaciones.findByCodigo("ALG-001").orElseThrow();}
 public record Porcion(LoteStock lote,int cantidad){}
 // Los llamadores bloquean primero Producto: todas las rutas usan el mismo orden de bloqueo.
 @Transactional public void entrada(Producto p,UbicacionInventario u,int cantidad,String codigo,LocalDate vencimiento) {
  if(!activo)return;u=ubicacion(u);
  if(cantidad<=0 || codigo==null || codigo.isBlank() || codigo.trim().length()>80 || vencimiento==null)throw new IllegalArgumentException("Registra lote y vencimiento para el ingreso");
  LoteStock lote=lotes.findByProductoIdAndUbicacionIdAndCodigo(p.getId(),u.getId(),codigo.trim()).orElse(null);
  if(lote==null){lote=new LoteStock();lote.setProducto(p);lote.setUbicacion(u);lote.setCodigo(codigo.trim());lote.setVencimiento(vencimiento);}
  if(!vencimiento.equals(lote.getVencimiento()))throw new IllegalArgumentException("El lote ya tiene otra fecha de vencimiento");
  lote.setCantidad(Math.addExact(lote.getCantidad(),cantidad));lotes.save(lote);traza(lote,cantidad,"ENTRADA",null);
 }
 @Transactional public List<Porcion> salida(Producto p,UbicacionInventario u,int cantidad,Venta venta,String motivo) {
  if(!activo)return List.of();u=ubicacion(u);
  if(cantidad<=0)throw new IllegalArgumentException("Cantidad invalida");
  LocalDate hoy=LocalDate.now(ZoneId.of("America/Lima"));
  List<LoteStock> disponibles=lotes.findByProductoIdAndUbicacionIdOrderByVencimientoAscIdAsc(p.getId(),u.getId()).stream()
   .filter(l->l.getCantidad()>0 && (!l.getVencimiento().isBefore(hoy) || Set.of("DANIO","AJUSTE_SALIDA","MERMA").contains(motivo))).toList();
  if(disponibles.stream().mapToLong(LoteStock::getCantidad).sum()<cantidad)throw new IllegalArgumentException("Lotes vigentes insuficientes para "+p.getNombre()+". Concilia los lotes o retira los vencidos");
  List<Porcion> usados=new ArrayList<>();int pendiente=cantidad;
  for(LoteStock lote:disponibles){if(pendiente==0)break;int tomar=Math.min(pendiente,lote.getCantidad());lote.setCantidad(lote.getCantidad()-tomar);lotes.save(lote);traza(lote,tomar,"SALIDA",venta);usados.add(new Porcion(lote,tomar));pendiente-=tomar;}
  return usados;
 }
 @Transactional public void transferir(Producto p,UbicacionInventario origen,UbicacionInventario destino,int cantidad){
  if(!activo)return;for(Porcion porcion:salida(p,origen,cantidad,null,"TRANSFERENCIA"))entrada(p,destino,porcion.cantidad(),porcion.lote().getCodigo(),porcion.lote().getVencimiento());
 }
 @Transactional public void devolver(Venta venta,Producto p,int cantidad){
  if(!activo)return;
  List<MovimientoLote> originales=movimientos.findByVentaIdAndLoteProductoIdAndTipoOrderByIdAsc(venta.getId(),p.getId(),"SALIDA");
  if(originales.stream().mapToLong(m->m.cantidad-m.devuelto).sum()<cantidad)throw new IllegalArgumentException("La venta no tiene trazabilidad suficiente de lotes para reponer. Registra el retorno mediante conteo fisico");
  int pendiente=cantidad;
  for(MovimientoLote m:originales){if(pendiente==0)break;int devolver=Math.min(pendiente,m.cantidad-m.devuelto);if(devolver==0)continue;
   m.devuelto+=devolver;m.lote.setCantidad(Math.addExact(m.lote.getCantidad(),devolver));lotes.save(m.lote);movimientos.save(m);traza(m.lote,devolver,"DEVOLUCION",venta);pendiente-=devolver;}
 }
 private void traza(LoteStock l,int cantidad,String tipo,Venta venta){MovimientoLote m=new MovimientoLote();m.lote=l;m.cantidad=cantidad;m.tipo=tipo;m.venta=venta;movimientos.save(m);}
 @Transactional public void contar(Usuario usuario,Long productoId,Long ubicacionId,String codigo,LocalDate vencimiento,int cantidad,String motivo){
  if(!activo)throw new IllegalArgumentException("Activa el control de lotes antes de conciliar");
  if(codigo==null || codigo.isBlank() || codigo.trim().length()>80 || vencimiento==null || cantidad<0 || motivo==null || motivo.trim().length()<5 || motivo.length()>250)throw new IllegalArgumentException("Revisa lote, vencimiento, cantidad y motivo");
  Producto p=productos.findByIdForUpdate(productoId).orElseThrow();UbicacionInventario u=ubicaciones.findById(ubicacionId).orElseThrow();
  if(!Boolean.TRUE.equals(u.getActivo()))throw new IllegalArgumentException("Ubicacion inactiva");
  LoteStock l=lotes.findByProductoIdAndUbicacionIdAndCodigo(productoId,ubicacionId,codigo.trim()).orElse(null);
  if(l==null){l=new LoteStock();l.setProducto(p);l.setUbicacion(u);l.setCodigo(codigo.trim());l.setVencimiento(vencimiento);}
  if(!vencimiento.equals(l.getVencimiento()))throw new IllegalArgumentException("El lote tiene otra fecha de vencimiento");
  int anterior=l.getCantidad();l.setCantidad(cantidad);lotes.saveAndFlush(l);
  long total=lotes.findByProductoIdAndUbicacionIdOrderByVencimientoAscIdAsc(productoId,ubicacionId).stream().mapToLong(LoteStock::getCantidad).sum();
  if(u.getTipo()==UbicacionInventario.Tipo.ALMACEN_GENERAL && reservas!=null && total<reservas.comprometido(p))throw new IllegalArgumentException("El conteo afecta pedidos reservados. Regulariza esos pedidos antes de continuar");
  if(total>Integer.MAX_VALUE)throw new IllegalArgumentException("Cantidad fuera de rango");
  InventarioUbicacion inv=inventarios.bloquear(productoId,ubicacionId).orElseGet(()->{var n=new InventarioUbicacion();n.setProducto(p);n.setUbicacion(u);return n;});
  int saldoAnterior=u.getTipo()==UbicacionInventario.Tipo.ALMACEN_GENERAL?(p.getStock()==null?0:p.getStock()):inv.getStock();
  inv.setStock((int)total);inventarios.save(inv);
  if(saldoAnterior!=(int)total){MovimientoUbicacion m=new MovimientoUbicacion();m.setProducto(p);m.setUbicacion(u);m.setUsuario(usuario);m.setTipo(total>saldoAnterior?"ENTRADA":"SALIDA");m.setMotivo("CONTEO_LOTE");m.setCantidad(Math.abs((int)total-saldoAnterior));m.setStockAnterior(saldoAnterior);m.setStockPosterior((int)total);m.setLote(codigo);m.setFechaVencimiento(vencimiento);m.setObservacion(motivo);kardex.save(m);}
  if(u.getTipo()==UbicacionInventario.Tipo.ALMACEN_GENERAL){p.setStock((int)total);productos.save(p);}
  traza(l,Math.abs(cantidad-anterior),"CONTEO",null);auditoria.registrar(usuario,"Stock de lote ajustado","lote/"+l.getId(),String.valueOf(anterior),cantidad+" "+motivo);
 }
 public List<LoteStock> disponibles(){return activo?lotes.findByCantidadGreaterThanOrderByVencimientoAsc(0):List.of();}
}
