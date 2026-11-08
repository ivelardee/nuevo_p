package com.example.acceso.service;

import com.example.acceso.model.*;
import com.example.acceso.repository.*;
import com.example.acceso.util.ExcelSimple;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.math.*;
import java.time.*;
import java.util.*;

@Service
@Transactional(readOnly=true)
public class HistorialCajaService {
 private final CajaSesionRepository cajas;
 private final VentaRepository ventas;
 private final VentaDetalleRepository detalles;
 private final MovimientoCajaRepository movimientos;
 private final NotaCreditoRepository notas;
 public HistorialCajaService(CajaSesionRepository c,VentaRepository v,VentaDetalleRepository d,MovimientoCajaRepository m,NotaCreditoRepository n){cajas=c;ventas=v;detalles=d;movimientos=m;notas=n;}
 public static boolean administrador(Usuario u){return u!=null && u.getCliente()==null && !Boolean.TRUE.equals(u.getCuentaSucursal()) && (Boolean.TRUE.equals(u.getEsSuperAdmin()) || u.getPerfil()!=null && "administrador".equalsIgnoreCase(u.getPerfil().getNombre()));}
 private boolean permitida(Usuario u,CajaSesion c){
  if(u==null || u.getCliente()!=null)return false;
  if(administrador(u))return true;
  if(Boolean.TRUE.equals(u.getCuentaSucursal()))return u.getUbicacionInventario()!=null && Objects.equals(u.getUbicacionInventario().getId(),c.getTienda().getId());
  return c.getOperador()!=null && Objects.equals(u.getId(),c.getOperador().getId()) || c.getCajero()!=null && Objects.equals(u.getId(),c.getCajero().getId());
 }
 public Page<CajaSesion> listar(Usuario u,LocalDate desde,LocalDate hasta,Long tienda,Boolean abierta,int pagina){
  if(u==null || u.getCliente()!=null)throw new ResponseStatusException(HttpStatus.FORBIDDEN);
  if(desde!=null && hasta!=null && hasta.isBefore(desde))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"El fin no puede ser anterior al inicio");
  Specification<CajaSesion> filtro=(root,q,cb)->{
   var condiciones=new ArrayList<jakarta.persistence.criteria.Predicate>();
   if(!administrador(u)){
    if(Boolean.TRUE.equals(u.getCuentaSucursal())){
     if(u.getUbicacionInventario()==null)return cb.disjunction();
     condiciones.add(cb.equal(root.get("tienda").get("id"),u.getUbicacionInventario().getId()));
    }else condiciones.add(cb.or(cb.equal(root.get("operador").get("id"),u.getId()),cb.equal(root.get("cajero").get("id"),u.getId())));
   }
   if(desde!=null)condiciones.add(cb.greaterThanOrEqualTo(root.get("fecha"),desde));
   if(hasta!=null)condiciones.add(cb.lessThanOrEqualTo(root.get("fecha"),hasta));
   if(tienda!=null)condiciones.add(cb.equal(root.get("tienda").get("id"),tienda));
   if(abierta!=null)condiciones.add(cb.equal(root.get("abierta"),abierta));
   return cb.and(condiciones.toArray(jakarta.persistence.criteria.Predicate[]::new));
  };
  return cajas.findAll(filtro,PageRequest.of(Math.max(0,pagina),25,Sort.by(Sort.Order.desc("fecha"),Sort.Order.desc("id"))));
 }
 public record Cabecera(Long id,String tienda,LocalDate fecha,String turno,String responsable,String operador,boolean abierta,BigDecimal inicial,LocalDateTime cierre,BigDecimal esperado,BigDecimal contado,BigDecimal diferencia,String observacion){}
 public record VentaFila(Long id,String comprobante,LocalDate fecha,String hora,String cliente,String vendedor,String estado,BigDecimal subtotal,BigDecimal descuento,BigDecimal total){}
 public record ProductoFila(String comprobante,String producto,int cantidad,BigDecimal precio,BigDecimal bruto,BigDecimal importe){}
 public record PagoFila(String comprobante,String metodo,BigDecimal importe,BigDecimal recibido,BigDecimal vuelto,String referencia){}
 public record MovimientoFila(LocalDateTime fecha,String tipo,BigDecimal monto,String motivo,String usuario){}
 public record NotaFila(String numero,String comprobante,LocalDateTime fecha,String motivo,BigDecimal total){}
 public record Reporte(Cabecera caja,List<VentaFila> ventas,List<ProductoFila> productos,List<PagoFila> pagos,List<MovimientoFila> movimientos,List<NotaFila> notas,Map<String,BigDecimal> porMedio,BigDecimal totalVentas,BigDecimal totalNotas,BigDecimal ventaNeta,BigDecimal efectivoCalculado,List<String> avisos){}
 private static BigDecimal dinero(Double v){return v==null?BigDecimal.ZERO.setScale(2):BigDecimal.valueOf(v).setScale(2,RoundingMode.HALF_UP);}
 private static String nombre(Usuario u){return u==null?"Sin registrar":Objects.toString(u.getNombre(),"Sin registrar");}
 private static String numero(Venta v){return v.getNumeroDocumento()==null?"Venta #"+v.getId():v.getNumeroDocumento();}
 public Reporte detalle(Usuario u,Long id){
  CajaSesion caja=cajas.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Caja no encontrada"));
  if(!permitida(u,caja))throw new ResponseStatusException(HttpStatus.FORBIDDEN,"No tienes acceso a esta caja");
  List<Venta> registros=ventas.findByCajaSesionId(id).stream().sorted(Comparator.comparing(Venta::getId)).toList();
  List<Long> ids=registros.stream().map(Venta::getId).toList();
  Map<Long,List<VentaDetalle>> porVenta=new HashMap<>();
  if(!ids.isEmpty())for(VentaDetalle d:detalles.findByVentaIdInOrderByVentaIdAscIdAsc(ids))porVenta.computeIfAbsent(d.getVenta().getId(),k->new ArrayList<>()).add(d);
  List<VentaFila> filas=new ArrayList<>();List<ProductoFila> productos=new ArrayList<>();List<PagoFila> pagos=new ArrayList<>();List<String> avisos=new ArrayList<>();Map<String,BigDecimal> medios=new TreeMap<>();
  BigDecimal total=BigDecimal.ZERO.setScale(2);
  for(Venta v:registros){
   BigDecimal importe=dinero(v.getTotal());total=total.add(importe);
   filas.add(new VentaFila(v.getId(),numero(v),v.getFecha(),v.getHora(),v.getNombreCliente(),nombre(v.getVendedor()),v.getEstado(),dinero(v.getSubtotal()),dinero(v.getDescuento()),importe));
   List<VentaDetalle> lineas=porVenta.getOrDefault(v.getId(),List.of());
   if(lineas.isEmpty()){
    productos.add(new ProductoFila(numero(v),v.getProducto()==null?"Venta sin detalle historico":v.getProducto().getNombre(),v.getCantidad()==null?0:v.getCantidad(),dinero(v.getPrecioVenta()),dinero(v.getSubtotal()),importe));
   }else{
    BigDecimal bruto=lineas.stream().map(d->d.getSubtotal()!=null?dinero(d.getSubtotal()):dinero(d.getPrecioUnitario()).multiply(BigDecimal.valueOf(d.getCantidad()==null?0:d.getCantidad()))).reduce(BigDecimal.ZERO,BigDecimal::add);
    BigDecimal acumulado=BigDecimal.ZERO,asignado=BigDecimal.ZERO;
    for(VentaDetalle d:lineas){BigDecimal base=d.getSubtotal()!=null?dinero(d.getSubtotal()):dinero(d.getPrecioUnitario()).multiply(BigDecimal.valueOf(d.getCantidad()==null?0:d.getCantidad()));acumulado=acumulado.add(base);
     BigDecimal hastaAqui=bruto.signum()>0?importe.multiply(acumulado).divide(bruto,2,RoundingMode.HALF_UP):null;
     BigDecimal neto=hastaAqui==null?null:hastaAqui.subtract(asignado);if(hastaAqui!=null)asignado=hastaAqui;
     productos.add(new ProductoFila(numero(v),d.getProducto()==null?"Producto no disponible":d.getProducto().getNombre(),d.getCantidad()==null?0:d.getCantidad(),dinero(d.getPrecioUnitario()),base,neto));
    }
   }
   if(v.getPagos().isEmpty()){
    String metodo=v.getMetodoPago()==null?"SIN_REGISTRAR":v.getMetodoPago();
    if(Set.of("SIN_REGISTRAR","MIXTO").contains(metodo))avisos.add(numero(v)+": pago historico sin desglose; no se atribuye a efectivo.");
    medios.merge(metodo,importe,BigDecimal::add);pagos.add(new PagoFila(numero(v),metodo,importe,v.getMontoRecibido()==null?null:dinero(v.getMontoRecibido()),v.getVuelto()==null?null:dinero(v.getVuelto()),null));
   }else for(VentaPago p:v.getPagos()){
    medios.merge(p.getMetodo(),p.getMonto(),BigDecimal::add);
    pagos.add(new PagoFila(numero(v),p.getMetodo(),p.getMonto(),p.getRecibido(),"EFECTIVO".equals(p.getMetodo()) && p.getRecibido()!=null?p.getRecibido().subtract(p.getMonto()):BigDecimal.ZERO.setScale(2),p.getReferencia()));
   }
  }
  List<MovimientoFila> mov=movimientos.findByCajaIdOrderByFechaDesc(id).stream().map(m->new MovimientoFila(m.getFecha(),m.getTipo(),m.getMonto(),m.getMotivo(),nombre(m.getUsuario()))).toList();
  List<NotaFila> nc=ids.isEmpty()?List.of():notas.findByVentaIdInOrderByFechaAsc(ids).stream().map(n->new NotaFila(n.getNumero(),numero(n.getVenta()),n.getFecha(),n.getMotivo(),dinero(n.getTotal()))).toList();
  BigDecimal totalNotas=nc.stream().map(NotaFila::total).reduce(BigDecimal.ZERO,BigDecimal::add);
  BigDecimal efectivo=caja.getMontoInicial().add(medios.getOrDefault("EFECTIVO",BigDecimal.ZERO));
  for(MovimientoFila m:mov)efectivo="INGRESO".equals(m.tipo())?efectivo.add(m.monto()):efectivo.subtract(m.monto());
  if(caja.getEfectivoContado()==null && !Boolean.TRUE.equals(caja.getAbierta()))avisos.add("Cierre historico sin arqueo registrado.");
  Cabecera cabecera=new Cabecera(caja.getId(),caja.getTienda().getNombre(),caja.getFecha(),caja.getTurno(),nombre(caja.getCajero()),nombre(caja.getOperador()),Boolean.TRUE.equals(caja.getAbierta()),caja.getMontoInicial(),caja.getFechaCierre(),caja.getEfectivoEsperado(),caja.getEfectivoContado(),caja.getDiferencia(),caja.getObservacionCierre());
  return new Reporte(cabecera,filas,productos,pagos,mov,nc,medios,total,totalNotas,total.subtract(totalNotas),efectivo,avisos);
 }
 public byte[] excel(Reporte r){
  List<List<?>> rows=new ArrayList<>();Cabecera c=r.caja();
  rows.add(Arrays.asList("Caja",c.id(),"Tienda",c.tienda(),"Fecha",c.fecha(),"Turno",c.turno()));
  rows.add(Arrays.asList("Responsable",c.responsable(),"Operador",c.operador(),"Estado",c.abierta()?"ABIERTA":"CERRADA"));
  rows.add(Arrays.asList("Inicial",c.inicial(),"Efectivo calculado",r.efectivoCalculado(),"Esperado al cierre",c.esperado(),"Contado",c.contado(),"Diferencia",c.diferencia()));
  rows.add(Arrays.asList("Fecha cierre",c.cierre(),"Observacion",c.observacion()));
  rows.add(Arrays.asList("Numero de ventas",r.ventas().size(),"Total ventas originales",r.totalVentas(),"Notas de credito",r.totalNotas(),"Venta neta",r.ventaNeta()));
  for(String aviso:r.avisos())rows.add(List.of("AVISO",aviso));
  rows.add(List.of("VENTAS: una fila por comprobante"));rows.add(List.of("Comprobante","Fecha","Hora","Cliente","Vendedor","Estado","Subtotal","Descuento","Total"));
  for(VentaFila v:r.ventas())rows.add(Arrays.asList(v.comprobante(),v.fecha(),v.hora(),v.cliente(),v.vendedor(),v.estado(),v.subtotal(),v.descuento(),v.total()));
  rows.add(List.of("PRODUCTOS: importes distribuidos despues de descuentos, antes de notas de credito"));rows.add(List.of("Comprobante","Producto","Cantidad","Precio unitario original","Importe original","Importe con descuento"));
  for(ProductoFila p:r.productos())rows.add(Arrays.asList(p.comprobante(),p.producto(),p.cantidad(),p.precio(),p.bruto(),p.importe()));
  rows.add(List.of("COBROS POR MEDIO: los recibidos y el vuelto no son ingresos adicionales"));rows.add(List.of("Comprobante","Medio","Importe aplicado","Recibido","Vuelto","Referencia"));
  for(PagoFila p:r.pagos())rows.add(Arrays.asList(p.comprobante(),p.metodo(),p.importe(),p.recibido(),p.vuelto(),p.referencia()));
  rows.add(List.of("TOTAL POR MEDIO"));for(var e:r.porMedio().entrySet())rows.add(List.of(e.getKey(),e.getValue()));
  rows.add(List.of("MOVIMIENTOS DE EFECTIVO"));rows.add(List.of("Fecha","Tipo","Monto","Motivo","Usuario"));
  for(MovimientoFila m:r.movimientos())rows.add(Arrays.asList(m.fecha(),m.tipo(),m.monto(),m.motivo(),m.usuario()));
  rows.add(List.of("NOTAS DE CREDITO: no confirman por si mismas un reembolso de dinero"));rows.add(List.of("Nota","Comprobante","Fecha","Motivo","Total"));
  for(NotaFila n:r.notas())rows.add(Arrays.asList(n.numero(),n.comprobante(),n.fecha(),n.motivo(),n.total()));
  return ExcelSimple.crear(rows);
 }
}
