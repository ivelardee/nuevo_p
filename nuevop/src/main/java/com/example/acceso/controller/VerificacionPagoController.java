package com.example.acceso.controller;

import com.example.acceso.service.PedidoService;
import com.example.acceso.util.PermissionUtil;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class VerificacionPagoController {
    private static final String OPCION_VERIFICACION_PAGOS = "Verificacion de Pagos";

    private final PedidoService pedidoService;

    public VerificacionPagoController(PedidoService pedidoService) {
        this.pedidoService = pedidoService;
    }

    @GetMapping("/verificacion-pagos")
    public String listar(HttpSession session, Model model) {
        if (!PermissionUtil.puedeVer(session, OPCION_VERIFICACION_PAGOS)) {
            return "redirect:/?error=sinPermiso";
        }
        var pedidos = pedidoService.listarTodos();
        long pendientes = pedidos.stream()
                .filter(p -> p.getEstadoPago() == null || "PENDIENTE".equalsIgnoreCase(p.getEstadoPago()))
                .count();
        long verificados = pedidos.stream()
                .filter(p -> "VERIFICADO".equalsIgnoreCase(p.getEstadoPago()))
                .count();
        model.addAttribute("pedidos", pedidos);
        model.addAttribute("pagosPendientes", pendientes);
        model.addAttribute("pagosVerificados", verificados);
        return "verificacion-pagos";
    }

    @PostMapping("/verificacion-pagos/{id}/verificar")
    public String verificar(@PathVariable Long id, HttpSession session, RedirectAttributes redirectAttributes) {
        return cambiarEstado(id, "VERIFICADO", session, redirectAttributes, "Pago verificado.");
    }

    @PostMapping("/verificacion-pagos/{id}/observar")
    public String observar(@PathVariable Long id, HttpSession session, RedirectAttributes redirectAttributes) {
        return cambiarEstado(id, "OBSERVADO", session, redirectAttributes, "Pago marcado como observado.");
    }

    @PostMapping("/verificacion-pagos/{id}/pendiente")
    public String pendiente(@PathVariable Long id, HttpSession session, RedirectAttributes redirectAttributes) {
        return cambiarEstado(id, "PENDIENTE", session, redirectAttributes, "Pago devuelto a pendiente.");
    }

    private String cambiarEstado(Long id, String estado, HttpSession session,
                                 RedirectAttributes redirectAttributes, String mensaje) {
        if (!PermissionUtil.puedeEditar(session, OPCION_VERIFICACION_PAGOS)) {
            redirectAttributes.addFlashAttribute("error", "No tienes permiso para verificar pagos.");
            return "redirect:/verificacion-pagos";
        }
        try {
            pedidoService.cambiarEstadoPago(id, estado);
            redirectAttributes.addFlashAttribute("success", mensaje);
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/verificacion-pagos";
    }
}
