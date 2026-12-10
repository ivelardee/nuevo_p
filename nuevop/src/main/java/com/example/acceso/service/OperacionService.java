package com.example.acceso.service;
import com.example.acceso.model.*;
import com.example.acceso.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.PageRequest;
import java.time.*;
import java.util.*;
@Service
public class OperacionService {
 @org.springframework.beans.factory.annotation.Autowired(required=false) private ReservaService reservas;
 @org.springframework.beans.factory.annotation.Autowired private PedidoRepository pedidos;
 @org.springframework.beans.factory.annotation.Autowired(required=false) private LoteService lotes;
 private final ProductoRepository productos; private final InventarioUbicacionRepository inventarios;
 private final UbicacionInventarioRepository ubicaciones; private final MovimientoUbicacionRepository movimientos;
 private final EventoAuditoriaRepository eventos; private final AuditoriaService auditoria;
 private final HistorialIngresoRepository ingresos; private final CajaSesionRepository cajas;
 public OperacionService(ProductoRepository p,InventarioUbicacionRepository i,UbicacionInventarioRepository u,MovimientoUbicacionRepository m,EventoAuditoriaRepository e,AuditoriaService a,HistorialIngresoRepository h,CajaSesionRepository c){productos=p;inventarios=i;ubicaciones=u;movimientos=m;eventos=e;auditoria=a;ingresos=h;cajas=c;}
 @Transactional(readOnly=true) public Map<String,Object> panel(int pagina) {
  Map<String,Object> datos=new HashMap<>();
  datos.put("pedidosReembolso",pedidos.findAllByOrderByFechaDescHoraDesc().stream().filter(p->MercadoPagoService.esMercadoPago(p.getMetodoPago()) && p.getVenta()==null && java.util.Set.of("VERIFICADO","REEMBOLSO_PENDIENTE","REEMBOLSADO").contains(java.util.Objects.toString(p.getEstadoPago(),""))).limit(50).toList());
  datos.put("lotesActivos",lotes.activo());datos.put("lotes",lotes.disponibles());
  datos.put("productos",productos.findAll().stream().filter(p->Integer.valueOf(1).equals(p.getEstado())).toList());
  datos.put("ubicaciones",ubicaciones.findAllByOrderByTipoAscNombreAsc());
  datos.put("alertasStock",inventarios.findAll().stream().filter(i->Integer.valueOf(1).equals(i.getProducto().getEstado()) && i.getStock()<=i.getStockMinimo()).toList());
  LocalDate hasta=LocalDate.now(ZoneId.of("America/Lima")).plusDays(30);
  datos.put("vencimientos",ingresos.findAllByOrderByFechaIngresoDesc().stream().filter(h->h.getFechaVencimiento()!=null && !h.getFechaVencimiento().isAfter(hasta)).limit(100).toList());
  datos.put("auditoria",eventos.findAllByOrderByFechaDesc(PageRequest.of(Math.max(0,pagina),50)));
  datos.put("cierres",cajas.findTop50ByAbiertaFalseOrderByFechaCierreDesc());return datos;
 }
 @Transactional public void conciliar(Usuario usuario,Long productoId,Long ubicacionId,Integer contado,String motivo) {
  if(lotes.activo())throw new IllegalArgumentException("Con control de lotes activo, registra el conteo por lote");
  if(contado==null || contado<0 || motivo==null || motivo.trim().length()<5 || motivo.length()>250)throw new IllegalArgumentException("Indica una cantidad fisica no negativa y un motivo de 5 a 250 caracteres");
  Producto producto=productos.findByIdForUpdate(productoId).orElseThrow(()->new IllegalArgumentException("Producto no encontrado"));
  UbicacionInventario ubicacion=ubicaciones.findById(ubicacionId).orElseThrow(()->new IllegalArgumentException("Ubicacion no encontrada"));
  if(!Boolean.TRUE.equals(ubicacion.getActivo()))throw new IllegalArgumentException("Ubicacion inactiva");
  InventarioUbicacion inv=inventarios.bloquear(productoId,ubicacionId).orElseGet(()->{var nuevo=new InventarioUbicacion();nuevo.setProducto(producto);nuevo.setUbicacion(ubicacion);return nuevo;});
  int anterior=ubicacion.getTipo()==UbicacionInventario.Tipo.ALMACEN_GENERAL?(producto.getStock()==null?0:producto.getStock()):inv.getStock();
  if(ubicacion.getTipo()==UbicacionInventario.Tipo.ALMACEN_GENERAL && reservas!=null && contado<reservas.comprometido(producto))throw new IllegalArgumentException("El conteo afecta pedidos reservados. Regulariza esos pedidos antes de continuar");
  inv.setStock(contado);inventarios.save(inv);
  if(ubicacion.getTipo()==UbicacionInventario.Tipo.ALMACEN_GENERAL){producto.setStock(contado);productos.save(producto);}
  if(anterior!=contado){MovimientoUbicacion m=new MovimientoUbicacion();m.setUbicacion(ubicacion);m.setProducto(producto);m.setUsuario(usuario);m.setTipo(contado>anterior?"ENTRADA":"SALIDA");m.setCantidad(Math.abs(contado-anterior));m.setStockAnterior(anterior);m.setStockPosterior(contado);m.setMotivo("CONTEO_FISICO");m.setReferencia("CONCILIACION");m.setObservacion(motivo.trim());movimientos.save(m);}
  auditoria.registrar(usuario,"Stock ajustado por conteo","producto/"+productoId+"/ubicacion/"+ubicacionId,String.valueOf(anterior),contado+" "+motivo.trim());
 }
}
