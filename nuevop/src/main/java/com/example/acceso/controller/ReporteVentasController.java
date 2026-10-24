package com.example.acceso.controller;

import com.example.acceso.model.*;
import com.example.acceso.repository.*;
import com.example.acceso.service.ProduccionService;
import com.example.acceso.util.*;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.ui.Model;
import org.springframework.http.*;
import org.springframework.web.server.ResponseStatusException;
import java.time.*;
import java.util.*;
import java.math.*;

@Controller
@RequestMapping("/ventas/reportes-detalle")
public class ReporteVentasController {
    private final VentaRepository ventas;
    private final ProduccionService produccion;
    private final MovimientoUbicacionRepository movimientos;
    private final MovimientoInventarioRepository generales;
    public ReporteVentasController(VentaRepository v, ProduccionService p, MovimientoUbicacionRepository m, MovimientoInventarioRepository g) {
        ventas=v; produccion=p; movimientos=m; generales=g;
    }
    public record Tabla(List<String> columnas, List<List<?>> filas) {}
    @GetMapping
    @Transactional(readOnly=true)
    public Object ver(@RequestParam(required=false) LocalDate desde, @RequestParam(required=false) LocalDate hasta,
            @RequestParam(defaultValue="") String marca, @RequestParam(defaultValue="") String categoria,
            @RequestParam(required=false) Long sucursalId, @RequestParam(defaultValue="detalle") String vista,
            @RequestParam(defaultValue="false") boolean excel, HttpSession session, Model model) {
        if (!(session.getAttribute("usuarioLogeado") instanceof Usuario usuario)) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        if (!Set.of("detalle","acumulado","movimientos").contains(vista)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Vista inválida");
        boolean permiso = vista.equals("movimientos")
            ? PermissionUtil.puedeVer(session,"Gestión de Productos") || PermissionUtil.puedeVer(session,"Gestion de Productos")
            : PermissionUtil.puedeVer(session,"Historial de Ventas");
        if (!permiso) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        LocalDate hoy=LocalDate.now(ZoneId.of("America/Lima"));
        if(desde==null) desde=hoy.withDayOfMonth(1);
        if(hasta==null) hasta=hoy;
        if(desde.isAfter(hasta)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"La fecha inicial no puede superar la final");
        List<UbicacionInventario> tiendas=produccion.ubicaciones(usuario);
        Set<Long> alcance=new HashSet<>(); tiendas.forEach(t -> alcance.add(t.getId()));
        if(sucursalId!=null && !alcance.contains(sucursalId)) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        if(sucursalId!=null) alcance.retainAll(Set.of(sucursalId));
        Tabla tabla;
        if(vista.equals("movimientos")) tabla=movimientos(desde,hasta,marca,categoria,alcance,tiendas);
        else tabla=ventas(ventas.findByFechaBetweenOrderByFechaDescHoraDescIdDesc(desde,hasta), alcance,marca,categoria,vista.equals("acumulado"));
        if(excel) return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION,"attachment; filename="+vista+"-"+desde+"-"+hasta+".xlsx")
            .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
            .body(ExcelSimple.crear(exportar(tabla,desde,hasta,marca,categoria)));
        model.addAttribute("tabla",tabla);model.addAttribute("tiendas",tiendas);
        model.addAttribute("desde",desde);model.addAttribute("hasta",hasta);model.addAttribute("marca",marca);
        model.addAttribute("categoria",categoria);model.addAttribute("sucursalId",sucursalId);model.addAttribute("vista",vista);
        return "reporte-ventas-detalle";
    }
    public static List<List<?>> exportar(Tabla t,LocalDate desde,LocalDate hasta,String marca,String categoria) {
        List<List<?>> rows=new ArrayList<>();rows.add(List.of("Desde",desde,"Hasta",hasta,"Marca",marca,"Categoría",categoria));
        rows.add(t.columnas());rows.addAll(t.filas());return rows;
    }
    private static boolean coincide(Producto p,String marca,String categoria) {
        return (marca.isBlank() || marca.trim().equalsIgnoreCase(p.getMarca()))
            && (categoria.isBlank() || p.getCategoria()!=null && categoria.trim().equalsIgnoreCase(p.getCategoria().getNombre()));
    }
    private static BigDecimal dinero(double valor) {return BigDecimal.valueOf(valor).setScale(2,RoundingMode.HALF_UP);}
    /** Una fila por producto; el total del comprobante aparece una sola vez por venta filtrada. */
    public static Tabla ventas(List<Venta> ventas,Set<Long> alcance,String marca,String categoria,boolean acumulado) {
        List<List<?>> rows=new ArrayList<>(); Map<Long,List<Object>> resumen=new LinkedHashMap<>();
        for(Venta v:ventas) {
            if(v.getCajaSesion()==null || !alcance.contains(v.getCajaSesion().getTienda().getId())
                || !Set.of("COMPLETADA","AJUSTADA","REVERSADA").contains(Objects.toString(v.getEstado(),"")))continue;
            List<VentaDetalle> detalles=v.getDetalles();
            double base=detalles.stream().mapToDouble(d -> d.getCantidad()*d.getPrecioUnitario()).sum();
            BigDecimal asignado=BigDecimal.ZERO; boolean primera=true;
            for(int index=0;index<detalles.size();index++) {
                VentaDetalle d=detalles.get(index);Producto p=d.getProducto();
                BigDecimal importe=index==detalles.size()-1?dinero(v.getTotal()).subtract(asignado)
                    :dinero(base>0?v.getTotal()*d.getCantidad()*d.getPrecioUnitario()/base:0);
                asignado=asignado.add(importe);
                if(!coincide(p,marca,categoria))continue;
                CajaSesion caja=v.getCajaSesion();
                rows.add(Arrays.asList(v.getNumeroDocumento(),v.getNombreCliente(),v.getTipoComprobante(),primera?dinero(v.getTotal()):null,
                    v.getFecha(),v.getVendedor()==null?"Sin vendedor":v.getVendedor().getNombre(),caja.getTienda().getNombre(),caja.getTurno(),
                    p.getNombre(),d.getCantidad(),p.getMarca(),p.getCategoria()==null?null:p.getCategoria().getNombre(),importe,v.getEstado()));
                primera=false;
                List<Object> a=resumen.computeIfAbsent(p.getId(),id -> new ArrayList<>(Arrays.asList(p.getId(),p.getNombre(),p.getMarca(),p.getCategoria()==null?null:p.getCategoria().getNombre(),0L,BigDecimal.ZERO)));
                a.set(4,(Long)a.get(4)+d.getCantidad());a.set(5,((BigDecimal)a.get(5)).add(importe));
            }
        }
        if(acumulado)return new Tabla(List.of("ID producto","Producto","Marca","Categoría","Cantidad vendida","Importe vendido S/"),new ArrayList<>(resumen.values()));
        return new Tabla(List.of("Comprobante","Cliente","Tipo de comprobante","Total de venta S/ (una vez)","Fecha","Vendedor","Sucursal","Turno","Producto","Cantidad","Marca","Categoría","Importe producto S/","Estado"),rows);
    }
    private Tabla movimientos(LocalDate desde,LocalDate hasta,String marca,String categoria,Set<Long> alcance,List<UbicacionInventario> tiendas) {
        List<List<?>> rows=new ArrayList<>();
        for(Long id:alcance) for(MovimientoUbicacion m:movimientos.findByUbicacionIdOrderByFechaDesc(id)) {
            if(m.getFecha().toLocalDate().isBefore(desde)||m.getFecha().toLocalDate().isAfter(hasta)||!coincide(m.getProducto(),marca,categoria))continue;
            rows.add(Arrays.asList(m.getFecha(),m.getUbicacion().getNombre(),m.getProducto().getNombre(),m.getProducto().getMarca(),m.getTipo(),m.getMotivo(),m.getCantidad(),m.getStockAnterior(),m.getStockPosterior(),m.getUsuario()==null?null:m.getUsuario().getNombre(),m.getReferencia(),m.getLote(),m.getFechaVencimiento(),m.getObservacion()));
        }
        boolean general=tiendas.stream().anyMatch(t->alcance.contains(t.getId())&&t.getTipo()==UbicacionInventario.Tipo.ALMACEN_GENERAL);
        if(general)for(MovimientoInventario m:generales.findAll()) {
            if(m.getFechaMovimiento().toLocalDate().isBefore(desde)||m.getFechaMovimiento().toLocalDate().isAfter(hasta)||!coincide(m.getProducto(),marca,categoria))continue;
            rows.add(Arrays.asList(m.getFechaMovimiento(),"Almacén general",m.getProducto().getNombre(),m.getProducto().getMarca(),m.getTipo(),m.getMotivo(),m.getCantidad(),m.getStockAnterior(),m.getStockPosterior(),m.getUsuario()==null?null:m.getUsuario().getNombre(),m.getVenta()==null?null:m.getVenta().getNumeroDocumento(),m.getLote(),m.getFechaVencimiento(),m.getObservacion()));
        }
        rows.sort(Comparator.comparing(row -> (LocalDateTime)row.get(0),Comparator.reverseOrder()));
        return new Tabla(List.of("Fecha","Sucursal","Producto","Marca","Tipo","Motivo","Cantidad","Stock anterior","Stock posterior","Usuario","Referencia","Lote","Vencimiento","Observación"),rows);
    }
}
