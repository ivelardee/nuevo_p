package com.example.acceso.controller;

import com.example.acceso.model.*;
import com.example.acceso.service.*;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller @RequestMapping("/ubicaciones")
public class UbicacionInventarioController {
    private final UbicacionInventarioService service; private final ProductoService productos;
    public UbicacionInventarioController(UbicacionInventarioService service, ProductoService productos) { this.service=service; this.productos=productos; }
    @GetMapping
    public String listar(@RequestParam(required=false) Long ubicacionId, HttpSession session, Model model) {
        if (session.getAttribute("usuarioLogeado") == null) return "redirect:/login";
        service.asegurarAlmacenMusas();
        UbicacionInventario actual = service.buscar(ubicacionId); if (actual == null) actual = service.almacenGeneral();
        model.addAttribute("ubicaciones", service.listar()); model.addAttribute("ubicacionActual", actual);
        model.addAttribute("inventarioUbicacion", service.inventario(actual.getId())); model.addAttribute("transferencias", service.transferencias());
        model.addAttribute("movimientosUbicacion", service.movimientos(actual.getId()));
        model.addAttribute("productos", productos.listarActivos()); model.addAttribute("formUbicacion", new UbicacionInventario());
        return "ubicaciones";
    }
    @PostMapping("/guardar")
    public String guardar(@ModelAttribute UbicacionInventario ubicacion, RedirectAttributes ra) {
        try { service.guardar(ubicacion); ra.addFlashAttribute("success", "Sucursal registrada correctamente."); }
        catch (IllegalArgumentException e) { ra.addFlashAttribute("error", e.getMessage()); }
        return "redirect:/ubicaciones";
    }
    @PostMapping("/transferir")
    public String transferir(@RequestParam Long origenId, @RequestParam Long destinoId, @RequestParam Long productoId,
            @RequestParam Integer cantidad, @RequestParam(required=false) String observacion, HttpSession session, RedirectAttributes ra) {
        try { service.transferir(origenId, destinoId, productoId, cantidad, observacion, (Usuario)session.getAttribute("usuarioLogeado"));
            ra.addFlashAttribute("success", "Transferencia registrada y stock actualizado."); }
        catch (IllegalArgumentException e) { ra.addFlashAttribute("error", e.getMessage()); }
        return "redirect:/ubicaciones?ubicacionId=" + origenId;
    }

    @PostMapping("/{id}/estado")
    public String cambiarEstado(@PathVariable Long id, RedirectAttributes ra) {
        try { service.cambiarEstado(id); ra.addFlashAttribute("success", "Estado de la sucursal actualizado."); }
        catch (IllegalArgumentException e) { ra.addFlashAttribute("error", e.getMessage()); }
        return "redirect:/ubicaciones";
    }
}
