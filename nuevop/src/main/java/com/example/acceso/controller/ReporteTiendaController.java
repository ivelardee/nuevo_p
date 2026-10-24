package com.example.acceso.controller;

import com.example.acceso.model.*;
import com.example.acceso.repository.*;
import com.example.acceso.service.*;
import com.example.acceso.util.PermissionUtil;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.ui.Model;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.*;
import java.time.*;
import java.util.*;
import java.math.BigDecimal;
import java.math.RoundingMode;

@Controller @RequestMapping("/ventas/reportes-tienda")
public class ReporteTiendaController {
    private final ProductoRepository productos;
    private final VentaRepository ventas;
    private final CompraRepository compras;
    private final InventarioUbicacionRepository inventario;
    private final NotaCreditoRepository notas;
    private final ProduccionService produccion;

    public ReporteTiendaController(ProductoRepository p, VentaRepository v, CompraRepository c,
            InventarioUbicacionRepository i, NotaCreditoRepository n, ProduccionService s) {
        productos=p; ventas=v; compras=c; inventario=i; notas=n; produccion=s;
    }
    public record Fila(String producto, long ventas, int stock, String unidad, Double costo, String origen,
            String marca, Integer unidadMaster, Double ultimoPrecio, LocalDate ultimaCompra,
            LocalDate ultimaVenta, Double diasGiro, long usoProduccion, double importe) {}
    public record Vendedor(String tienda,String turno,String cajero,String vendedor,long cantidad,double total) {}
    public record Documento(String tipo,long cantidad,double total) {}
    public record Uso(String producto,String ubicacion,String responsable,long cantidad) {}
    public record Reporte(List<Fila> filas,List<Vendedor> vendedores,long sinVentas,long inactivos,
            long ultima,long ficha,long sinCosto,List<Documento> documentos,List<Uso> produccion,int diasBase) {}

    private Usuario autorizar(HttpSession s) {
        if (!(s.getAttribute("usuarioLogeado") instanceof Usuario u) || !PermissionUtil.puedeVer(s,"Historial de Ventas"))
            throw new org.springframework.web.server.ResponseStatusException(HttpStatus.FORBIDDEN);
        return u;
    }
    @GetMapping @Transactional(readOnly=true)
    public String ver(@RequestParam(required=false) String mes,@RequestParam(required=false) Long tiendaId,
            @RequestParam(defaultValue="") String proveedor,@RequestParam(defaultValue="") String marca,HttpSession s,Model m) {
        Usuario u=autorizar(s); YearMonth periodo=periodo(mes);
        List<UbicacionInventario> ubicaciones=produccion.ubicaciones(u);
        m.addAttribute("reporte",construir(u,periodo,tiendaId,proveedor,marca,ubicaciones));
        m.addAttribute("tiendas",ubicaciones); m.addAttribute("mes",periodo.toString());
        m.addAttribute("tiendaId",tiendaId); m.addAttribute("proveedor",filtro(proveedor)); m.addAttribute("marca",filtro(marca));
        return "reportes-tienda";
    }
    private YearMonth periodo(String mes) {
        try { return mes==null || mes.isBlank()?YearMonth.now(ZoneId.of("America/Lima")):YearMonth.parse(mes); }
        catch(Exception e) { throw new org.springframework.web.server.ResponseStatusException(HttpStatus.BAD_REQUEST,"Mes inválido"); }
    }
    public static int diasBase(YearMonth mes,LocalDate hoy) {
        if(mes.isAfter(YearMonth.from(hoy))) return 0;
        return mes.equals(YearMonth.from(hoy))?hoy.getDayOfMonth():mes.lengthOfMonth();
    }
    public static Double giro(int stock,long unidades,int dias) {
        return stock<0 || unidades<=0 || dias<=0?null:Math.round(stock*(double)dias/unidades*100.0)/100.0;
    }
    public static String tipoDocumento(String documento) {
        String d=documento==null?"":documento.trim();
        if(d.isEmpty())return "SIN DOCUMENTO";
        if(d.matches("[0-9]{11}"))return "RUC";
        if(d.matches("[0-9]{8}"))return "DNI";
        return "OTRO";
    }
    private boolean incluida(Venta v,Set<Long> alcance) {
        return v!=null && v.getCajaSesion()!=null && v.getCajaSesion().getTienda()!=null && alcance.contains(v.getCajaSesion().getTienda().getId())
                && v.getEstado()!=null && Set.of("COMPLETADA","AJUSTADA","REVERSADA").contains(v.getEstado());
    }
    private static String filtro(String texto) { return texto==null?"":texto.trim(); }
    private static BigDecimal dinero(Double valor) {
        return valor!=null && Double.isFinite(valor)?BigDecimal.valueOf(valor).setScale(2,RoundingMode.HALF_UP):BigDecimal.ZERO.setScale(2);
    }
    private static Double costoValido(Double valor) { return valor!=null && Double.isFinite(valor) && valor>=0?valor:null; }
    private static List<VentaDetalle> lineas(Venta venta) {
        List<VentaDetalle> lineas=venta.getDetalles()==null?List.of():venta.getDetalles().stream()
            .filter(d->d.getProducto()!=null && d.getProducto().getId()!=null && d.getCantidad()!=null && d.getCantidad()>0).toList();
        if(!lineas.isEmpty() || venta.getProducto()==null || venta.getProducto().getId()==null || venta.getCantidad()==null || venta.getCantidad()<=0)return lineas;
        VentaDetalle anterior=new VentaDetalle();anterior.setProducto(venta.getProducto());anterior.setCantidad(venta.getCantidad());anterior.setPrecioUnitario(venta.getPrecioVenta());return List.of(anterior);
    }
    private static Map<Long,BigDecimal> pesos(List<VentaDetalle> lineas) {
        Map<Long,BigDecimal> pesos=new LinkedHashMap<>();
        for(VentaDetalle d:lineas)pesos.merge(d.getProducto().getId(),dinero(d.getPrecioUnitario()).max(BigDecimal.ZERO).multiply(BigDecimal.valueOf(d.getCantidad())),BigDecimal::add);
        if(pesos.values().stream().allMatch(v->v.signum()==0))for(VentaDetalle d:lineas)pesos.merge(d.getProducto().getId(),BigDecimal.valueOf(d.getCantidad()),BigDecimal::add);
        return pesos;
    }
    /** Asignar el residual de céntimos a la última línea conserva el total del documento. */
    private static Map<Long,BigDecimal> repartir(BigDecimal total,Map<Long,BigDecimal> pesos) {
        Map<Long,BigDecimal> resultado=new LinkedHashMap<>();
        List<Map.Entry<Long,BigDecimal>> validos=pesos.entrySet().stream().filter(e->e.getValue().signum()>0).toList();
        BigDecimal base=validos.stream().map(Map.Entry::getValue).reduce(BigDecimal.ZERO,BigDecimal::add),asignado=BigDecimal.ZERO;
        for(int indice=0;indice<validos.size();indice++) {
            var item=validos.get(indice);BigDecimal monto=indice==validos.size()-1?total.subtract(asignado)
                :total.multiply(item.getValue()).divide(base,2,RoundingMode.DOWN);
            resultado.put(item.getKey(),monto);asignado=asignado.add(monto);
        }
        return resultado;
    }
    private Reporte construir(Usuario u,YearMonth mes,Long tiendaId,String proveedor,String marca,List<UbicacionInventario> ubicaciones) {
        Set<Long> permitidas=new HashSet<>();ubicaciones.forEach(t->permitidas.add(t.getId()));
        if(tiendaId!=null && !permitidas.contains(tiendaId))throw new org.springframework.web.server.ResponseStatusException(HttpStatus.FORBIDDEN);
        Set<Long> alcance=tiendaId==null?permitidas:Set.of(tiendaId);
        Map<Long,Long> cantidades=new HashMap<>();Map<Long,BigDecimal> importes=new HashMap<>();
        Map<String,Vendedor> vendedores=new LinkedHashMap<>();Map<String,Documento> documentos=new LinkedHashMap<>();
        for(String tipo:List.of("RUC","DNI","SIN DOCUMENTO","OTRO"))documentos.put(tipo,new Documento(tipo,0,0));
        int dias=diasBase(mes,LocalDate.now(ZoneId.of("America/Lima")));
        if(alcance.isEmpty())return new Reporte(List.of(),List.of(),0,0,0,0,0,new ArrayList<>(documentos.values()),List.of(),dias);
        Map<Long,List<NotaCredito>> notasVenta=new HashMap<>();
        for(NotaCredito n:notas.findAll())if(n.getVenta()!=null && n.getVenta().getId()!=null)notasVenta.computeIfAbsent(n.getVenta().getId(),x->new ArrayList<>()).add(n);
        for(Venta v:ventas.findByFechaBetweenOrderByFechaDescHoraDescIdDesc(mes.atDay(1),mes.atEndOfMonth())) {
            if(!incluida(v,alcance))continue;
            BigDecimal total=dinero(v.getTotal()).max(BigDecimal.ZERO),neto=total;
            List<VentaDetalle> detalle=lineas(v);
            Map<Long,BigDecimal> pesosOriginales=pesos(detalle);
            if("REVERSADA".equals(v.getEstado()))neto=BigDecimal.ZERO;
            else {
                Map<Long,BigDecimal> porProducto=repartir(total,pesosOriginales);
                Map<Long,Long> unidades=new LinkedHashMap<>();
                for(VentaDetalle d:detalle)unidades.merge(d.getProducto().getId(),(long)d.getCantidad(),Long::sum);
                for(NotaCredito n:notasVenta.getOrDefault(v.getId(),List.of())) {
                    Map<Long,BigDecimal> pesosDevueltos=new LinkedHashMap<>();
                    for(NotaCreditoDetalle d:n.getDetalles()) {
                        if(d.getProducto()==null || !unidades.containsKey(d.getProducto().getId()) || d.getCantidad()==null || d.getCantidad()<=0)continue;
                        Long id=d.getProducto().getId();unidades.put(id,Math.max(0,unidades.get(id)-d.getCantidad()));
                        pesosDevueltos.merge(id,dinero(d.getPrecioUnitario()).max(BigDecimal.ZERO).multiply(BigDecimal.valueOf(d.getCantidad())),BigDecimal::add);
                    }
                    if(pesosDevueltos.values().stream().noneMatch(valor->valor.signum()>0))pesosDevueltos=pesosOriginales;
                    BigDecimal devuelto=dinero(n.getTotal()).max(BigDecimal.ZERO).min(neto);
                    repartir(devuelto,pesosDevueltos).forEach((id,monto)->porProducto.merge(id,monto.negate(),BigDecimal::add));
                    neto=neto.subtract(devuelto);
                }
                unidades.forEach((id,cantidad)->cantidades.merge(id,cantidad,Long::sum));
                porProducto.forEach((id,monto)->importes.merge(id,monto,BigDecimal::add));
            }
            String tipo=tipoDocumento(v.getDocumentoCliente());Documento doc=documentos.get(tipo);
            documentos.put(tipo,new Documento(tipo,doc.cantidad()+1,dinero(doc.total()).add(neto).doubleValue()));
            CajaSesion caja=v.getCajaSesion();Usuario vendedor=v.getVendedor(),cajero=caja.getCajero();
            String key=caja.getTienda().getId()+"/"+Objects.toString(caja.getTurno(),"")+"/"+(cajero==null?"sin":cajero.getId())+"/"+(vendedor==null?"sin":vendedor.getId());
            Vendedor previo=vendedores.get(key);
            vendedores.put(key,new Vendedor(caja.getTienda().getNombre(),Objects.toString(caja.getTurno(),"Sin turno"),
                cajero==null?"Sin cajero registrado":Objects.toString(cajero.getNombre(),"Sin cajero registrado"),
                vendedor==null?"Sin vendedor registrado":Objects.toString(vendedor.getNombre(),"Sin vendedor registrado"),
                previo==null?1:previo.cantidad()+1,dinero(previo==null?0.0:previo.total()).add(neto).doubleValue()));
        }
        Map<Long,LocalDate> ultimaVenta=new HashMap<>();
        for(Venta v:ventas.findAll()) {
            if(!incluida(v,alcance) || "REVERSADA".equals(v.getEstado()) || v.getFecha()==null)continue;
            Map<Long,Integer> devueltas=new HashMap<>();
            for(NotaCredito n:notasVenta.getOrDefault(v.getId(),List.of()))for(NotaCreditoDetalle d:n.getDetalles())if(d.getProducto()!=null && d.getCantidad()!=null && d.getCantidad()>0)devueltas.merge(d.getProducto().getId(),d.getCantidad(),Integer::sum);
            Map<Long,Integer> vendidas=new HashMap<>();for(VentaDetalle d:lineas(v))vendidas.merge(d.getProducto().getId(),d.getCantidad(),Integer::sum);
            for(var item:vendidas.entrySet())if(item.getValue()>devueltas.getOrDefault(item.getKey(),0))ultimaVenta.merge(item.getKey(),v.getFecha(),(a,b)->a.isAfter(b)?a:b);
        }
        Map<Long,Double> costos=new HashMap<>();Map<Long,LocalDate> fechasCompra=new HashMap<>();
        List<Compra> lista=new ArrayList<>(compras.findAll());lista.removeIf(compra->compra.getFecha()==null);lista.sort(Comparator.comparing(Compra::getFecha).thenComparing(Compra::getId,Comparator.nullsFirst(Comparator.naturalOrder())));
        for(Compra c:lista)for(CompraDetalle d:c.getDetalles()) {
            if(d.getProducto()==null || d.getProducto().getId()==null)continue;
            Long id=d.getProducto().getId();fechasCompra.put(id,c.getFecha().toLocalDate());
            Double costo=d.getCostoUnitario();costos.put(id,costoValido(costo));
        }
        Map<Long,Integer> stock=new HashMap<>();
        List<Producto> catalogo=productos.findAll();
        boolean incluyeGeneral=ubicaciones.stream().anyMatch(t->alcance.contains(t.getId()) && t.getTipo()==UbicacionInventario.Tipo.ALMACEN_GENERAL);
        if(incluyeGeneral)for(Producto p:catalogo)stock.put(p.getId(),p.getStock()==null?0:p.getStock());
        for(UbicacionInventario ubicacion:ubicaciones)if(alcance.contains(ubicacion.getId()) && ubicacion.getTipo()!=UbicacionInventario.Tipo.ALMACEN_GENERAL)
            for(InventarioUbicacion i:inventario.findByUbicacionIdOrderByProductoNombreAsc(ubicacion.getId()))
                if(i.getProducto()!=null)stock.merge(i.getProducto().getId(),i.getStock()==null?0:i.getStock(),Integer::sum);
        Map<Long,Long> uso=new HashMap<>();Map<String,Uso> usos=new LinkedHashMap<>();
        for(MovimientoUbicacion m:produccion.consumos(u,mes,tiendaId)) {
            Producto p=m.getProducto();
            if(p==null || m.getUbicacion()==null || !alcance.contains(m.getUbicacion().getId()) || m.getCantidad()==null || m.getCantidad()<=0 || !coincide(p,proveedor,marca))continue;
            uso.merge(p.getId(),(long)m.getCantidad(),Long::sum);
            Usuario responsable=m.getResponsableProduccion();
            String key=p.getId()+"/"+m.getUbicacion().getId()+"/"+(responsable==null?"sin":responsable.getId());
            Uso previo=usos.get(key);usos.put(key,new Uso(p.getNombre(),m.getUbicacion().getNombre(),responsable==null?"Sin responsable registrado":responsable.getNombre(),(previo==null?0:previo.cantidad())+m.getCantidad()));
        }
        List<Fila> filas=new ArrayList<>();long inactivos=0;
        for(Producto p:catalogo) {
            if(!coincide(p,proveedor,marca))continue;
            if(!Integer.valueOf(1).equals(p.getEstado())){inactivos++;continue;}
            Double costo=costos.get(p.getId());String origen="Última compra";
            if(costo==null){costo=costoValido(p.getCostoFicha());origen=costo==null?"Sin costo registrado":"Ficha";}
            long unidades=Math.max(0,cantidades.getOrDefault(p.getId(),0L));int actual=stock.getOrDefault(p.getId(),0);
            filas.add(new Fila(p.getNombre(),unidades,actual,p.getUnidadMedida(),costo,origen,p.getMarca(),p.getUnidadMaster(),costos.get(p.getId()),fechasCompra.get(p.getId()),ultimaVenta.get(p.getId()),giro(actual,unidades,dias),uso.getOrDefault(p.getId(),0L),importes.getOrDefault(p.getId(),BigDecimal.ZERO).doubleValue()));
        }
        filas.sort(Comparator.comparing(Fila::producto));
        return new Reporte(filas,new ArrayList<>(vendedores.values()),filas.stream().filter(f->f.ventas()==0).count(),inactivos,
                filas.stream().filter(f->f.origen().equals("Última compra")).count(),filas.stream().filter(f->f.origen().equals("Ficha")).count(),
                filas.stream().filter(f->f.costo()==null).count(),new ArrayList<>(documentos.values()),new ArrayList<>(usos.values()),dias);
    }
    private boolean coincide(Producto p,String proveedor,String marca) {
        String filtroProveedor=filtro(proveedor).toLowerCase(Locale.ROOT),filtroMarca=filtro(marca);
        return (filtroProveedor.isEmpty() || (p.getProveedor()!=null && p.getProveedor().getRazonSocial()!=null && p.getProveedor().getRazonSocial().toLowerCase(Locale.ROOT).contains(filtroProveedor)))
            && (filtroMarca.isEmpty() || filtro(p.getMarca()).equalsIgnoreCase(filtroMarca));
    }
    @GetMapping("/excel") @Transactional(readOnly=true)
    public ResponseEntity<byte[]> excel(@RequestParam(required=false) String mes,@RequestParam(required=false) Long tiendaId,
            @RequestParam(defaultValue="") String proveedor,@RequestParam(defaultValue="") String marca,HttpSession s) {
        Usuario usuario=autorizar(s);YearMonth periodo=periodo(mes);List<UbicacionInventario> ubicaciones=produccion.ubicaciones(usuario);
        Reporte r=construir(usuario,periodo,tiendaId,proveedor,marca,ubicaciones);
        List<List<?>> rows=new ArrayList<>();rows.add(List.of("Mes de ventas",periodo.toString(),"Días base",r.diasBase()));
        rows.add(List.of("Proveedor",filtro(proveedor),"Marca",filtro(marca),"Ubicaciones",ubicaciones.stream().filter(t->tiendaId==null || tiendaId.equals(t.getId())).map(UbicacionInventario::getNombre).collect(java.util.stream.Collectors.joining(", "))));
        rows.add(List.of("Producto","Ventas (unidades)","Ventas netas S/","Stock actual (unidades)","Unidad master (unidades/caja)","Unidad de medida","Último precio compra S/","Fecha última compra","Fecha última venta","Días de giro","Uso producción (unidades)","Costo referencia S/","Origen costo","Marca"));
        for(Fila f:r.filas())rows.add(Arrays.asList(f.producto(),f.ventas(),f.importe(),f.stock(),f.unidadMaster(),f.unidad(),f.ultimoPrecio(),f.ultimaCompra(),f.ultimaVenta(),f.diasGiro(),f.usoProduccion(),f.costo(),f.origen(),f.marca()));
        rows.add(List.of());rows.add(List.of("Tienda","Turno","Cajero","Vendedor","Ventas","Venta neta S/"));
        for(Vendedor v:r.vendedores())rows.add(List.of(v.tienda(),v.turno(),v.cajero(),v.vendedor(),v.cantidad(),v.total()));
        rows.add(List.of());rows.add(List.of("Documento cliente","Comprobantes","Venta neta S/"));
        for(Documento d:r.documentos())rows.add(List.of(d.tipo(),d.cantidad(),d.total()));
        rows.add(List.of());rows.add(List.of("Producto consumido","Ubicación","Responsable producción","Unidades consumidas"));
        for(Uso uso:r.produccion())rows.add(List.of(uso.producto(),uso.ubicacion(),uso.responsable(),uso.cantidad()));
        return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION,"attachment; filename=reportes-tienda.xlsx")
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(com.example.acceso.util.ExcelSimple.crear(rows));
    }
}
