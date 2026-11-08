package com.example.acceso.service;

import com.example.acceso.model.*;
import com.example.acceso.repository.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.beans.factory.annotation.Value;
import java.util.*;
import java.time.LocalDate;

@Service
public class ConciliacionLotesService {
    private final JdbcTemplate jdbc;
    private final ProductoRepository productos;
    private final UbicacionInventarioRepository ubicaciones;
    private final InventarioUbicacionRepository inventarios;
    private final LoteStockRepository lotes;
    private final AuditoriaService auditoria;
    private final boolean activo;
    public ConciliacionLotesService(JdbcTemplate jdbc,ProductoRepository p,UbicacionInventarioRepository u,InventarioUbicacionRepository i,LoteStockRepository l,AuditoriaService a,@Value("${app.lotes.enabled:false}") boolean activo) {
        this.jdbc=jdbc;productos=p;ubicaciones=u;inventarios=i;lotes=l;auditoria=a;this.activo=activo;
    }
    private boolean historicosDisponibles() {
        return jdbc.execute((org.springframework.jdbc.core.ConnectionCallback<Boolean>) c -> {
            try(var rs=c.getMetaData().getTables(c.getCatalog(),null,"lote_adopcion",null)){return rs.next();}
        });
    }
    @Transactional(readOnly=true)
    public List<Map<String,Object>> historicos() {
        if(!historicosDisponibles())return List.of();
        return jdbc.queryForList("SELECT h.id,p.nombre AS producto,h.numero_lote,h.fecha_vencimiento,COALESCE(h.cantidad_restante,h.cantidad,0) AS disponible,COALESCE(SUM(a.cantidad),0) AS asignado FROM lote_stock h JOIN producto p ON p.id=h.id_producto LEFT JOIN lote_adopcion a ON a.lote_historico_id=h.id GROUP BY h.id,p.nombre,h.numero_lote,h.fecha_vencimiento,h.cantidad_restante,h.cantidad ORDER BY h.id");
    }
    public record Diferencia(Long productoId,String producto,Long ubicacionId,String ubicacion,int fisico,long enLotes) {}
    @Transactional(readOnly=true)
    public List<Diferencia> diferencias() {
        List<Diferencia> result=new ArrayList<>();
        Map<String,Long> cantidades=new HashMap<>();
        for(LoteStock lote:lotes.findAll()) cantidades.merge(lote.getProducto().getId()+":"+lote.getUbicacion().getId(),(long)lote.getCantidad(),Long::sum);
        Map<String,Integer> stockPorSede=new HashMap<>();
        for(InventarioUbicacion inv:inventarios.findAll())
            stockPorSede.put(inv.getProducto().getId()+":"+inv.getUbicacion().getId(),Objects.requireNonNullElse(inv.getStock(),0));
        var sedes=ubicaciones.findAll().stream().filter(u->Boolean.TRUE.equals(u.getActivo())).toList();
        for(Producto producto:productos.findAll()) {
            if(!Integer.valueOf(1).equals(producto.getEstado()))continue;
            for(UbicacionInventario sede:sedes) {
                String key=producto.getId()+":"+sede.getId();
                int fisico=sede.getTipo()==UbicacionInventario.Tipo.ALMACEN_GENERAL ? Objects.requireNonNullElse(producto.getStock(),0):stockPorSede.getOrDefault(key,0);
                long enLotes=cantidades.getOrDefault(key,0L);
                if(fisico!=enLotes)result.add(new Diferencia(producto.getId(),producto.getNombre(),sede.getId(),sede.getNombre(),fisico,enLotes));
            }
        }
        return result;
    }
    @Transactional
    public void preparar(Usuario usuario,Long productoId,Long ubicacionId,String codigo,LocalDate vencimiento,int cantidad) {
        if(activo)throw new IllegalArgumentException("El control ya está activo; usa el conteo por lote para ajustar existencias.");
        if(codigo==null || codigo.isBlank() || codigo.trim().length()>80 || vencimiento==null || cantidad<0 || cantidad>1000000)throw new IllegalArgumentException("Completa un lote de hasta 80 caracteres, vencimiento y cantidad entre 0 y 1000000.");
        Producto producto=productos.findByIdForUpdate(productoId).orElseThrow(()->new IllegalArgumentException("Producto no encontrado."));
        UbicacionInventario ubicacion=ubicaciones.findById(ubicacionId).orElseThrow(()->new IllegalArgumentException("Ubicación no encontrada."));
        if(!Boolean.TRUE.equals(ubicacion.getActivo()) || !Integer.valueOf(1).equals(producto.getEstado()))throw new IllegalArgumentException("Producto o ubicación inactivos.");
        LoteStock lote=lotes.findByProductoIdAndUbicacionIdAndCodigo(productoId,ubicacionId,codigo.trim()).orElse(null);
        if(lote!=null && !vencimiento.equals(lote.getVencimiento()))throw new IllegalArgumentException("El lote ya tiene otra fecha de vencimiento.");
        if(lote==null){lote=new LoteStock();lote.setProducto(producto);lote.setUbicacion(ubicacion);lote.setCodigo(codigo.trim());lote.setVencimiento(vencimiento);}
        int anterior=lote.getCantidad();
        long otros=lotes.findByProductoIdAndUbicacionIdOrderByVencimientoAscIdAsc(productoId,ubicacionId).stream().filter(x->!x.getCodigo().equals(codigo.trim())).mapToLong(LoteStock::getCantidad).sum();
        int fisico=ubicacion.getTipo()==UbicacionInventario.Tipo.ALMACEN_GENERAL ? Objects.requireNonNullElse(producto.getStock(),0):inventarios.bloquear(productoId,ubicacionId).map(InventarioUbicacion::getStock).orElse(0);
        if(otros+cantidad>fisico)throw new IllegalArgumentException("La suma de lotes supera el stock físico de esta sede. Corrige primero el inventario o los lotes.");
        lote.setCantidad(cantidad);lotes.saveAndFlush(lote);
        auditoria.registrar(usuario,"PREPARACION_LOTE","lote/"+lote.getId(),String.valueOf(anterior),String.valueOf(cantidad));
    }
    @Transactional
    public void asignarHistorico(Usuario usuario,Long historicoId,Long ubicacionId,int cantidad) {
        if(activo || cantidad<=0)throw new IllegalArgumentException("La asignación inicial requiere control desactivado y cantidad positiva.");
        Long productoId=jdbc.queryForObject("SELECT id_producto FROM lote_stock WHERE id=?",Long.class,historicoId);
        productos.findByIdForUpdate(productoId).orElseThrow();
        Map<String,Object> h=jdbc.queryForMap("SELECT * FROM lote_stock WHERE id=? FOR UPDATE",historicoId);
        int disponible=((Number)Objects.requireNonNullElse(h.get("cantidad_restante"),h.get("cantidad"))).intValue();
        Integer asignado=jdbc.queryForObject("SELECT COALESCE(SUM(cantidad),0) FROM lote_adopcion WHERE lote_historico_id=?",Integer.class,historicoId);
        if((long)asignado+cantidad>disponible)throw new IllegalArgumentException("La cantidad supera el saldo histórico pendiente de asignar.");
        String codigo=Objects.toString(h.get("numero_lote"),"");
        LocalDate vencimiento=h.get("fecha_vencimiento")==null?null:((java.sql.Date)h.get("fecha_vencimiento")).toLocalDate();
        var existente=lotes.findByProductoIdAndUbicacionIdAndCodigo(productoId,ubicacionId,codigo);
        if(existente.isPresent() && jdbc.queryForObject("SELECT COUNT(*) FROM lote_adopcion WHERE lote_historico_id=? AND lote_operacion_id=?",Integer.class,historicoId,existente.get().getId())>0)
            throw new IllegalArgumentException("Este lote histórico ya fue asignado a esa sede; no se duplicó.");
        preparar(usuario,productoId,ubicacionId,codigo,vencimiento,Math.addExact(existente.map(LoteStock::getCantidad).orElse(0),cantidad));
        LoteStock lote=lotes.findByProductoIdAndUbicacionIdAndCodigo(productoId,ubicacionId,codigo).orElseThrow();
        jdbc.update("INSERT INTO lote_adopcion(lote_historico_id,lote_operacion_id,cantidad,usuario_id) VALUES (?,?,?,?)",historicoId,lote.getId(),cantidad,usuario.getId());
    }
}
