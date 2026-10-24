package com.example.acceso.controller;

import com.example.acceso.model.MovimientoInventario;
import com.example.acceso.model.Usuario;
import com.example.acceso.service.InventarioService;
import com.example.acceso.service.UbicacionInventarioService;
import com.example.acceso.util.PermissionUtil;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.LinkedHashMap;
import java.util.Map;

@Controller
public class InventarioController {

    private static final String OPCION_PRODUCTOS = "Gestión de Productos";

    @Autowired
    private InventarioService inventarioService;
    @Autowired private UbicacionInventarioService ubicacionInventarioService;

    @GetMapping("/inventario/listar")
    public String listarInventario() {
        return "redirect:/ubicaciones";
    }

    @GetMapping("/inventario/api/productos/{productoId}/movimientos")
    @ResponseBody
    public ResponseEntity<?> movimientos(@PathVariable Long productoId, HttpSession session) {
        if (session.getAttribute("usuarioLogeado") == null) return ResponseEntity.status(401).body("Inicia sesion.");
        if (!puedeVer(session)) return ResponseEntity.status(403).body("No tienes permiso para ver inventario.");
        return ResponseEntity.ok(inventarioService.obtenerMovimientos(productoId).stream()
                .map(this::mapearMovimiento)
                .toList());
    }

    @GetMapping("/inventario/api/productos/{productoId}/excel")
    @org.springframework.transaction.annotation.Transactional(readOnly=true)
    public ResponseEntity<?> exportar(@PathVariable Long productoId, HttpSession session) {
        if(session.getAttribute("usuarioLogeado")==null)return ResponseEntity.status(401).build();
        if(!puedeVer(session))return ResponseEntity.status(403).build();
        java.util.List<java.util.List<?>> filas=new java.util.ArrayList<>();
        filas.add(java.util.List.of("Fecha","Producto","Tipo","Motivo","Cantidad","Stock anterior","Stock posterior","Usuario","Lote","Vencimiento","Observación"));
        for(var m:inventarioService.obtenerMovimientos(productoId)) filas.add(java.util.Arrays.asList(m.getFechaMovimiento(),m.getProducto().getNombre(),m.getTipo(),m.getMotivo(),m.getCantidad(),m.getStockAnterior(),m.getStockPosterior(),m.getUsuario()==null?null:m.getUsuario().getNombre(),m.getLote(),m.getFechaVencimiento(),m.getObservacion()));
        return ResponseEntity.ok().header("Content-Disposition","attachment; filename=movimientos-"+productoId+".xlsx")
            .contentType(org.springframework.http.MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
            .body(com.example.acceso.util.ExcelSimple.crear(filas));
    }
    @PostMapping("/inventario/api/movimientos")
    @ResponseBody
    public ResponseEntity<?> registrarMovimiento(@RequestParam Long productoId,
                                                 @RequestParam(required = false) Long ubicacionId,
                                                 @RequestParam String tipo,
                                                 @RequestParam String motivo,
                                                 @RequestParam Integer cantidad,
                                                 @RequestParam(required = false) String observacion,
                                                 @RequestParam(required = false) String lote,
                                                 @RequestParam(required = false) java.time.LocalDate fechaVencimiento,
                                                 HttpSession session) {
        Object usuarioObj = session.getAttribute("usuarioLogeado");
        if (!(usuarioObj instanceof Usuario usuario)) return ResponseEntity.status(401).body("Inicia sesion.");
        if (!puedeEditar(session)) return ResponseEntity.status(403).body("No tienes permiso para modificar inventario.");
        try {
            if (ubicacionId != null) {
                var movimiento = ubicacionInventarioService.ajustar(
                        ubicacionId, productoId, tipo, motivo, cantidad, observacion, usuario, lote, fechaVencimiento);
                return ResponseEntity.ok(Map.of("tipo", movimiento.getTipo(), "cantidad", movimiento.getCantidad(),
                        "stockAnterior", movimiento.getStockAnterior(), "stockPosterior", movimiento.getStockPosterior()));
            }
            MovimientoInventario movimiento = inventarioService.registrarMovimiento(
                    productoId, tipo, motivo, cantidad, observacion, usuario, lote, fechaVencimiento);
            return ResponseEntity.ok(mapearMovimiento(movimiento));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    private boolean puedeVer(HttpSession session) {
        return PermissionUtil.puedeVer(session, OPCION_PRODUCTOS)
                || PermissionUtil.puedeVer(session, "Gestion de Productos");
    }

    private boolean puedeEditar(HttpSession session) {
        return PermissionUtil.puedeEditar(session, OPCION_PRODUCTOS)
                || PermissionUtil.puedeEditar(session, "Gestion de Productos");
    }

    private Map<String, Object> mapearMovimiento(MovimientoInventario movimiento) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("fecha", movimiento.getFechaMovimiento());
        map.put("tipo", movimiento.getTipo());
        map.put("motivo", movimiento.getMotivo());
        map.put("cantidad", movimiento.getCantidad());
        map.put("stockAnterior", movimiento.getStockAnterior());
        map.put("stockPosterior", movimiento.getStockPosterior());
        map.put("usuario", movimiento.getUsuario() != null ? movimiento.getUsuario().getNombre() : null);
        map.put("observacion", movimiento.getObservacion());
        map.put("lote", movimiento.getLote());map.put("fechaVencimiento", movimiento.getFechaVencimiento());
        return map;
    }
}
