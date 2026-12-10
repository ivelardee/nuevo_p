package com.example.acceso.service;
import com.example.acceso.model.*;
import com.example.acceso.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.*;
import java.util.*;
@Service
public class ProduccionService {
 @org.springframework.beans.factory.annotation.Autowired private AuditoriaService auditoria;
 @org.springframework.beans.factory.annotation.Autowired(required=false) private ReservaService reservas;

 @org.springframework.beans.factory.annotation.Autowired(required=false) private LoteService lotes;

 private final UbicacionInventarioRepository ubicaciones;
 private final InventarioUbicacionRepository inventario;
 private final ProductoRepository productos;
 private final UsuarioRepository usuarios;
 private final MovimientoUbicacionRepository movimientos;
 private final CajaService caja;
 public ProduccionService(UbicacionInventarioRepository u,InventarioUbicacionRepository i,ProductoRepository p,UsuarioRepository us,MovimientoUbicacionRepository m,CajaService c){ubicaciones=u;inventario=i;productos=p;usuarios=us;movimientos=m;caja=c;}
 public List<UbicacionInventario> ubicaciones(Usuario u){return ubicaciones.findAll().stream().filter(t->Boolean.TRUE.equals(t.getActivo()) && caja.permitida(u,t)).toList();}
 public List<Usuario> responsables(Usuario u){Set<Long> ids=new HashSet<>();ubicaciones(u).forEach(t->ids.add(t.getId()));return usuarios.findAll().stream().filter(p->!Boolean.TRUE.equals(p.getCuentaSucursal()) && Boolean.TRUE.equals(p.getActivo()) && Integer.valueOf(1).equals(p.getEstado()) && p.getCliente()==null && p.getUbicacionInventario()!=null && ids.contains(p.getUbicacionInventario().getId())).toList();}
 public List<MovimientoUbicacion> consumos(Usuario u,YearMonth mes,Long ubicacionId){Set<Long> ids=new HashSet<>();ubicaciones(u).forEach(t->ids.add(t.getId()));if(ubicacionId!=null && !ids.contains(ubicacionId))throw new IllegalArgumentException("Ubicación no permitida");return movimientos.findByMotivoAndFechaGreaterThanEqualAndFechaLessThanOrderByFechaDesc("PRODUCCION",mes.atDay(1).atStartOfDay(),mes.plusMonths(1).atDay(1).atStartOfDay()).stream().filter(m->ids.contains(m.getUbicacion().getId()) && (ubicacionId==null || ubicacionId.equals(m.getUbicacion().getId())) && "SALIDA".equals(m.getTipo())).toList();}
 @Transactional
 public MovimientoUbicacion consumir(Usuario operador,Long ubicacionId,Long productoId,Long responsableId,Integer cantidad,String observacion){
  if(cantidad==null || cantidad<=0)throw new IllegalArgumentException("Ingrese una cantidad entera mayor a cero");
  if(observacion!=null && observacion.length()>500)throw new IllegalArgumentException("La observación admite hasta 500 caracteres");
  UbicacionInventario t=ubicaciones(operador).stream().filter(x->x.getId().equals(ubicacionId)).findFirst().orElseThrow(()->new IllegalArgumentException("Ubicación no permitida"));
  Usuario responsable=responsables(operador).stream().filter(x->x.getId().equals(responsableId) && x.getUbicacionInventario().getId().equals(ubicacionId)).findFirst().orElseThrow(()->new IllegalArgumentException("Seleccione un responsable activo asignado al almacén o tienda"));
  Producto p=productos.findByIdForUpdate(productoId).orElseThrow(()->new IllegalArgumentException("Producto no encontrado"));
  if(!Integer.valueOf(1).equals(p.getEstado()))throw new IllegalArgumentException("Producto inactivo");
  InventarioUbicacion i=inventario.bloquear(productoId,ubicacionId).orElseThrow(()->new IllegalArgumentException("No hay inventario de este producto en la ubicación"));
  int anterior=t.getTipo()==UbicacionInventario.Tipo.ALMACEN_GENERAL?(p.getStock()==null?0:p.getStock()):(i.getStock()==null?0:i.getStock());
  if(t.getTipo()==UbicacionInventario.Tipo.ALMACEN_GENERAL && reservas!=null && cantidad>reservas.disponible(p))throw new IllegalArgumentException("El stock esta reservado para pedidos");
  if(cantidad>anterior)throw new IllegalArgumentException("Stock insuficiente. Disponible: "+anterior);
  if(lotes!=null)lotes.salida(p,t,cantidad,null,"PRODUCCION");
  i.setStock(anterior-cantidad);
  if(t.getTipo()==UbicacionInventario.Tipo.ALMACEN_GENERAL)p.setStock(i.getStock());
  MovimientoUbicacion m=new MovimientoUbicacion();m.setProducto(p);m.setUbicacion(t);m.setTipo("SALIDA");m.setMotivo("PRODUCCION");m.setReferencia("USO-PRODUCCION");m.setCantidad(cantidad);m.setStockAnterior(anterior);m.setStockPosterior(i.getStock());m.setUsuario(operador);m.setResponsableProduccion(responsable);m.setObservacion(observacion==null?null:observacion.trim());m.setFecha(LocalDateTime.now(ZoneId.of("America/Lima")));MovimientoUbicacion guardado=movimientos.save(m);
  if(auditoria!=null)auditoria.registrar(operador,"Consumo de produccion registrado","producto/"+productoId+"/ubicacion/"+ubicacionId,AuditoriaService.datos("nombre",p.getNombre(),"stock",anterior),AuditoriaService.datos("nombre",p.getNombre(),"stock",i.getStock(),"cantidad",cantidad,"responsable",responsable.getNombre(),"observacion",observacion));
  return guardado;
 }
}
