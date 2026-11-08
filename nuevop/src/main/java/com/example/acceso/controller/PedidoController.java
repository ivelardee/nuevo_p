package com.example.acceso.controller;

import com.example.acceso.model.Pedido;
import com.example.acceso.service.PdfService;
import com.example.acceso.service.PedidoService;
import com.example.acceso.service.VentaService;
import com.example.acceso.util.PermissionUtil;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class PedidoController {
    private static final String OPCION_PEDIDOS = "Pedidos";
    private final PedidoService pedidoService;
    private final PdfService pdfService;
    private final VentaService ventaService;

    public PedidoController(PedidoService pedidoService, PdfService pdfService, VentaService ventaService) {
        this.pedidoService = pedidoService;
        this.pdfService = pdfService;
        this.ventaService = ventaService;
    }

    @GetMapping("/pedidos")
    public String listar(HttpSession session, Model model) {
        if (!PermissionUtil.puedeVer(session, OPCION_PEDIDOS)) {
            return "redirect:/?error=sinPermiso";
        }
        model.addAttribute("pedidos", pedidoService.listarTodos());
        model.addAttribute("pedidosPendientes", pedidoService.contarPendientes());
        return "pedidos";
    }

    @PostMapping("/pedidos/{id}/estado")
    public String cambiarEstado(@PathVariable Long id,
                                @RequestParam String estado,
                                HttpSession session,
                                RedirectAttributes redirectAttributes) {
        if (!PermissionUtil.puedeEditar(session, OPCION_PEDIDOS)) {
            redirectAttributes.addFlashAttribute("error", "No tienes permiso para actualizar pedidos.");
            return "redirect:/pedidos";
        }
        try {
            pedidoService.cambiarEstado(id, estado);
            redirectAttributes.addFlashAttribute("success", "Pedido actualizado.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/pedidos";
    }

    @PostMapping("/pedidos/{id}/notificar-correo")
    public String notificarCorreo(@PathVariable Long id, HttpSession session, RedirectAttributes redirectAttributes) {
        if (!PermissionUtil.puedeEditar(session, OPCION_PEDIDOS)) {
            redirectAttributes.addFlashAttribute("error", "No tienes permiso para notificar pedidos.");
            return "redirect:/pedidos";
        }
        try {
            pedidoService.notificarListoPorCorreo(id);
            redirectAttributes.addFlashAttribute("success", "Cliente notificado por correo.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/pedidos";
    }

    @PostMapping("/pedidos/{id}/notificar-whatsapp")
    public String notificarWhatsapp(@PathVariable Long id, HttpSession session, RedirectAttributes redirectAttributes) {
        if (!PermissionUtil.puedeEditar(session, OPCION_PEDIDOS)) {
            redirectAttributes.addFlashAttribute("error", "No tienes permiso para notificar pedidos.");
            return "redirect:/pedidos";
        }
        try {
            return "redirect:" + pedidoService.crearWhatsappListoUrl(id);
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
            return "redirect:/pedidos";
        }
    }

    @GetMapping({"/pedidos/{id}/nota-venta", "/pedidos/{id}/boleta"})
    public ResponseEntity<byte[]> descargarBoletaAdmin(@PathVariable Long id, HttpSession session) throws Exception {
        if (!PermissionUtil.puedeVer(session, OPCION_PEDIDOS)) {
            return ResponseEntity.status(403).build();
        }
        Pedido pedido = pedidoService.buscarPorId(id);
        if (pedido == null || pedido.getVenta() == null) {
            return ResponseEntity.notFound().build();
        }
        byte[] pdf = pdfService.generarFacturaVenta(pedido.getVenta(), ventaService.obtenerDetallesPorVenta(pedido.getVenta()));
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=nota-venta-pedido-" + pedido.getId() + ".pdf")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }
}
