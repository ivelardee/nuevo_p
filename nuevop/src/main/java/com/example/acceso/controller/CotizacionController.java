package com.example.acceso.controller;
import com.example.acceso.dto.DetalleVentaDTO;

import com.example.acceso.model.*;
import com.example.acceso.service.*;
import com.example.acceso.util.PermissionUtil;
import jakarta.servlet.http.HttpSession;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.*;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
import java.util.*;

@Controller
@RequestMapping("/cotizaciones")
public class CotizacionController {
    private static final String OPCION_COTIZACIONES = "Cotizaciones";
    private final CotizacionService cotizacionService;
    private final ProductoService productoService;
    private final PdfService pdfService;
    private final CorreoService correoService;

    public CotizacionController(CotizacionService cotizacionService, ProductoService productoService,
                                PdfService pdfService, CorreoService correoService) {
        this.cotizacionService = cotizacionService;
        this.productoService = productoService;
        this.pdfService = pdfService;
        this.correoService = correoService;
    }

    @GetMapping
    public String listar(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
                         HttpSession session, Model model) {
        if (session.getAttribute("usuarioLogeado") == null) return "redirect:/login";
        if (!PermissionUtil.puedeVer(session, OPCION_COTIZACIONES)) return "redirect:/?error=sinPermiso";
        model.addAttribute("cotizaciones", cotizacionService.listar(desde, hasta));
        model.addAttribute("productos", productoService.listarTodos());
        model.addAttribute("desde", desde);
        model.addAttribute("hasta", hasta);
        return "cotizaciones";
    }

    @PostMapping("/guardar")
    @ResponseBody
    public Map<String, Object> guardar(@RequestBody Map<String, Object> data, HttpSession session) {
        try {
            Usuario usuario = (Usuario) session.getAttribute("usuarioLogeado");
            if (usuario == null) throw new IllegalStateException("Usuario no autenticado");
            if (!PermissionUtil.puedeCrear(session, OPCION_COTIZACIONES)) throw new IllegalStateException("No tienes permiso para crear cotizaciones");
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> items = (List<Map<String, Object>>) data.get("productos");
            List<DetalleVentaDTO> detalles = new ArrayList<>();
            for (Map<String, Object> item : items) {
                DetalleVentaDTO d = new DetalleVentaDTO();
                d.setProductoId(Long.valueOf(item.get("id").toString()));
                d.setCantidad(Integer.valueOf(item.get("cantidad").toString()));
                d.setPrecioUnitario(Double.valueOf(item.get("precio").toString()));
                detalles.add(d);
            }
            LocalDate vencimiento = data.get("fechaVencimiento") == null || data.get("fechaVencimiento").toString().isBlank()
                    ? null : LocalDate.parse(data.get("fechaVencimiento").toString());
            Cotizacion cotizacion = cotizacionService.guardar(usuario, texto(data, "documentoCliente"),
                    texto(data, "nombreCliente"), vencimiento, texto(data, "observacion"), detalles);
            return Map.of("status", "success", "id", cotizacion.getId(), "numero", cotizacion.getNumero());
        } catch (Exception e) {
            return Map.of("status", "error", "message", e.getMessage());
        }
    }

    @GetMapping("/api/{id}")
    @ResponseBody
    public Map<String, Object> detalle(@PathVariable Long id) {
        Cotizacion c = cotizacionService.buscar(id);
        if (c == null) return Map.of("status", "error", "message", "Cotizacion no encontrada");
        List<Map<String, Object>> productos = new ArrayList<>();
        for (CotizacionDetalle d : cotizacionService.detalles(c)) {
            productos.add(Map.of("id", d.getProducto().getId(), "nombre", d.getProducto().getNombre(),
                    "cantidad", d.getCantidad(), "precio", d.getPrecioUnitario(), "subtotal", d.getSubtotal()));
        }
        Map<String, Object> cotizacion = new LinkedHashMap<>();
        cotizacion.put("id", c.getId());
        cotizacion.put("numero", c.getNumero());
        cotizacion.put("documentoCliente", c.getDocumentoCliente());
        cotizacion.put("nombreCliente", c.getNombreCliente());
        cotizacion.put("fecha", c.getFecha());
        cotizacion.put("fechaVencimiento", c.getFechaVencimiento());
        cotizacion.put("observacion", c.getObservacion());
        cotizacion.put("estado", c.getEstado());
        cotizacion.put("total", c.getTotal());
        return Map.of("status", "success", "cotizacion", cotizacion, "productos", productos);
    }

    @GetMapping("/api/activas")
    @ResponseBody
    public List<Map<String, Object>> activas() {
        List<Map<String, Object>> resultado = new ArrayList<>();
        for (Cotizacion c : cotizacionService.listarActivasVigentes()) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", c.getId());
            item.put("numero", c.getNumero());
            item.put("cliente", c.getNombreCliente());
            item.put("documento", c.getDocumentoCliente());
            item.put("total", c.getTotal());
            item.put("vence", c.getFechaVencimiento());
            resultado.add(item);
        }
        return resultado;
    }

    @GetMapping("/api/cargar/{id}")
    @ResponseBody
    public Map<String, Object> cargar(@PathVariable Long id) {
        try {
            cotizacionService.buscarActivaVigente(id);
            return detalle(id);
        } catch (Exception e) {
            return Map.of("status", "error", "message", e.getMessage());
        }
    }

    @GetMapping("/pdf/{id}")
    public ResponseEntity<byte[]> pdf(@PathVariable Long id) {
        try {
            Cotizacion c = cotizacionService.buscar(id);
            if (c == null) return ResponseEntity.notFound().build();
            byte[] bytes = pdfService.generarCotizacion(c, cotizacionService.detalles(c));
            return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF)
                    .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + c.getNumero() + ".pdf\"").body(bytes);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }

    @PostMapping("/enviar/{id}")
    @ResponseBody
    public Map<String, Object> enviar(@PathVariable Long id, @RequestBody Map<String, String> data) {
        try {
            Cotizacion c = cotizacionService.buscar(id);
            if (c == null) throw new IllegalArgumentException("Cotizacion no encontrada");
            correoService.enviarPdf(data.get("correo"), "Cotizacion " + c.getNumero(),
                    "Adjuntamos la cotizacion solicitada.", c.getNumero() + ".pdf",
                    pdfService.generarCotizacion(c, cotizacionService.detalles(c)));
            return Map.of("status", "success");
        } catch (Exception e) {
            return Map.of("status", "error", "message", e.getMessage());
        }
    }

    @PostMapping("/eliminar/{id}")
    @ResponseBody
    public Map<String, Object> eliminar(@PathVariable Long id) {
        try {
            cotizacionService.eliminar(id);
            return Map.of("status", "success");
        } catch (Exception e) {
            return Map.of("status", "error", "message", e.getMessage());
        }
    }

    private String texto(Map<String, Object> data, String key) {
        return data.get(key) == null ? "" : data.get(key).toString();
    }
}
