package com.example.acceso.controller;
import com.example.acceso.model.*;
import com.example.acceso.service.*;
import com.example.acceso.util.PermissionUtil;
import jakarta.servlet.http.HttpSession;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;
import java.math.BigDecimal;
import java.util.*;
@RestController @RequestMapping("/ventas/caja")
public class CajaController {
 @org.springframework.beans.factory.annotation.Autowired private com.example.acceso.repository.InventarioUbicacionRepository inventario;
 @GetMapping("/{id}/stock") @org.springframework.transaction.annotation.Transactional
 public Object stock(@PathVariable Long id, HttpSession s) {
  CajaSesion caja=service.validar(usuario(s),id);
  return inventario.findByUbicacionIdOrderByProductoNombreAsc(caja.getTienda().getId()).stream()
    .map(i -> Map.of("id",i.getProducto().getId(),"stock",i.getStock()==null?0:i.getStock())).toList();
 }
 @org.springframework.beans.factory.annotation.Autowired private ArqueoCajaService arqueo;
 private final CajaService service;
 public CajaController(CajaService s) { service=s; }
 private Usuario usuario(HttpSession s) {
  if(!(s.getAttribute("usuarioLogeado") instanceof Usuario u)) throw new IllegalArgumentException("Inicia sesión");
  if(!PermissionUtil.puedeCrear(s,"Nueva Venta")) throw new IllegalArgumentException("No tienes permiso para operar caja");
  return u;
 }
 private Map<String,Object> dto(CajaSesion c) { return Map.of("id",c.getId(),"tiendaId",c.getTienda().getId(),"tienda",c.getTienda().getNombre(),"cajero",c.getCajero().getNombre(),"cajeroId",c.getCajero().getId(),"turno",c.getTurno(),"fecha",c.getFecha(),"montoInicial",c.getMontoInicial(),"stand",CajaService.esStand(c.getTienda())); }
 @GetMapping public Map<String,Object> datos(HttpSession s) {
  Usuario u=usuario(s); return Map.of("tiendas",service.tiendas(u).stream().map(t -> Map.of("id",t.getId(),"nombre",t.getNombre())).toList(),"cajas",service.activas(u).stream().map(this::dto).toList());
 }
 @GetMapping("/personal/{id}") public Object personal(@PathVariable Long id,HttpSession s) {
  Usuario u=usuario(s); if(service.tiendas(u).stream().noneMatch(t -> t.getId().equals(id))) throw new IllegalArgumentException("Tienda no permitida");
  return service.personal(id).stream().map(p -> Map.of("id",p.getId(),"nombre",p.getNombre()+(p.getDniTrabajador()==null?"":" · DNI "+p.getDniTrabajador()))).toList();
 }
 public record Apertura(Long tiendaId, Long cajeroId, String turno, BigDecimal montoInicial) {}
 @PostMapping public Object abrir(@RequestBody Apertura a,HttpSession s) { return dto(service.abrir(usuario(s),a.tiendaId(),a.cajeroId(),a.turno(),a.montoInicial())); }
 public record Cierre(BigDecimal contado,String observacion) {}
 public record Movimiento(String tipo,BigDecimal monto,String motivo) {}
 @GetMapping("/{id}/arqueo") public Object arqueo(@PathVariable Long id,HttpSession s){return arqueo.consultar(usuario(s),id);}
 @PostMapping("/{id}/movimientos") public Object mover(@PathVariable Long id,@RequestBody Movimiento m,HttpSession s){arqueo.mover(usuario(s),id,m.tipo(),m.monto(),m.motivo());return Map.of("ok",true);}
 @PostMapping("/{id}/cerrar") public Object cerrar(@PathVariable Long id,@RequestBody Cierre cierre,HttpSession s) { arqueo.cerrar(usuario(s),id,cierre.contado(),cierre.observacion()); return Map.of("ok",true); }
 @ExceptionHandler(IllegalArgumentException.class) public ResponseEntity<?> error(IllegalArgumentException e) { return ResponseEntity.badRequest().body(Map.of("message",e.getMessage())); }
}
