package com.example.acceso.controller;
import com.example.acceso.dto.CompraDetalleDTO;

import com.example.acceso.model.Compra;
import com.example.acceso.model.Proveedor;
import com.example.acceso.model.Usuario;
import com.example.acceso.service.*;
import com.example.acceso.util.PermissionUtil;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/proveedores")
public class ProveedorController {
    private static final String OPCION_PROVEEDORES = "Gestion de Proveedores";
    private final ProveedorService proveedorService;
    private final CompraService compraService;
    private final ProductoService productoService;
    private final ApiService apiService;

    public ProveedorController(ProveedorService proveedorService, CompraService compraService,
                               ProductoService productoService, ApiService apiService) {
        this.proveedorService = proveedorService;
        this.compraService = compraService;
        this.productoService = productoService;
        this.apiService = apiService;
    }

    @GetMapping
    public String listar(HttpSession session, Model model) {
        if (session.getAttribute("usuarioLogeado") == null) return "redirect:/login";
        if (!PermissionUtil.puedeVer(session, OPCION_PROVEEDORES)) return "redirect:/?error=sinPermiso";
        model.addAttribute("proveedores", proveedorService.listar());
        model.addAttribute("compras", compraService.listar());
        model.addAttribute("productos", productoService.listarActivos());
        if (!model.containsAttribute("formProveedor")) model.addAttribute("formProveedor", new Proveedor());
        PermissionUtil.agregarPermisos(model, session, OPCION_PROVEEDORES, "permisoProveedor");
        return "proveedores";
    }

    @GetMapping("/buscar-documento/{documento}")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> buscarDocumento(@PathVariable String documento, HttpSession session) {
        if (session.getAttribute("usuarioLogeado") == null) {
            return ResponseEntity.status(401).body(Map.of("error", true, "mensaje", "La sesion ha expirado."));
        }
        if (!documento.matches("\\d{8}|\\d{11}")) {
            return ResponseEntity.badRequest().body(Map.of(
                    "error", true, "mensaje", "Ingrese un DNI de 8 digitos o RUC de 11 digitos."));
        }
        Map<String, Object> resultado = apiService.consultarDocumento(documento);
        if (Boolean.TRUE.equals(resultado.get("error"))) {
            return ResponseEntity.badRequest().body(resultado);
        }
        return ResponseEntity.ok(resultado);
    }

    @PostMapping("/guardar")
    public String guardar(@ModelAttribute("formProveedor") Proveedor proveedor, HttpSession session, RedirectAttributes ra) {
        if (proveedor.getId() == null && !PermissionUtil.puedeCrear(session, OPCION_PROVEEDORES)) {
            ra.addFlashAttribute("error", "No tienes permiso para crear proveedores.");
            return "redirect:/proveedores";
        }
        if (proveedor.getId() != null && !PermissionUtil.puedeEditar(session, OPCION_PROVEEDORES)) {
            ra.addFlashAttribute("error", "No tienes permiso para editar proveedores.");
            return "redirect:/proveedores";
        }
        try {
            proveedorService.guardar(proveedor);
            ra.addFlashAttribute("success", "Proveedor guardado correctamente.");
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/proveedores";
    }

    @PostMapping("/estado/{id}")
    public String cambiarEstado(@PathVariable Long id, HttpSession session, RedirectAttributes ra) {
        if (!PermissionUtil.puedeEditar(session, OPCION_PROVEEDORES)) {
            ra.addFlashAttribute("error", "No tienes permiso para cambiar el estado.");
            return "redirect:/proveedores";
        }
        try {
            proveedorService.cambiarEstado(id);
            ra.addFlashAttribute("success", "Estado actualizado.");
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/proveedores";
    }

    @PostMapping("/eliminar/{id}")
    public String eliminar(@PathVariable Long id, HttpSession session, RedirectAttributes ra) {
        if (!PermissionUtil.puedeEliminar(session, OPCION_PROVEEDORES)) {
            ra.addFlashAttribute("error", "No tienes permiso para eliminar proveedores.");
            return "redirect:/proveedores";
        }
        try {
            proveedorService.eliminar(id);
            ra.addFlashAttribute("success", "Proveedor eliminado.");
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/proveedores";
    }

    @PostMapping("/compras")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> registrarCompra(@jakarta.validation.Valid @RequestBody CompraRequest request, HttpSession session) {
        try {
            if (!PermissionUtil.puedeCrear(session, OPCION_PROVEEDORES)) {
                throw new IllegalArgumentException("No tienes permiso para registrar compras.");
            }
            Usuario usuario = (Usuario) session.getAttribute("usuarioLogeado");
            if (usuario == null) throw new IllegalArgumentException("La sesion ha expirado.");
            Compra compra = compraService.registrar(request.getProveedorId(), request.getNumeroComprobante(), request.getDetalles(), usuario);
            return ResponseEntity.ok(Map.of("status", "success", "compraId", compra.getId(), "total", compra.getTotal()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("status", "error", "message", e.getMessage()));
        }
    }

    public static class CompraRequest {
        @jakarta.validation.constraints.NotNull @jakarta.validation.constraints.Positive
        private Long proveedorId;
        @jakarta.validation.constraints.Size(max=100)
        private String numeroComprobante;
        @jakarta.validation.Valid @jakarta.validation.constraints.NotEmpty @jakarta.validation.constraints.Size(max=1000)
        private List<CompraDetalleDTO> detalles;
        public Long getProveedorId() { return proveedorId; }
        public void setProveedorId(Long proveedorId) { this.proveedorId = proveedorId; }
        public String getNumeroComprobante() { return numeroComprobante; }
        public void setNumeroComprobante(String numeroComprobante) { this.numeroComprobante = numeroComprobante; }
        public List<CompraDetalleDTO> getDetalles() { return detalles; }
        public void setDetalles(List<CompraDetalleDTO> detalles) { this.detalles = detalles; }
    }
}
