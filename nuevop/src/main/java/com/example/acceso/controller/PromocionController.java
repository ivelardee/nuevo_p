package com.example.acceso.controller;

import com.example.acceso.model.Promocion;
import com.example.acceso.service.CategoriaService;
import com.example.acceso.service.ProductoService;
import com.example.acceso.service.PromocionService;
import com.example.acceso.util.PermissionUtil;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.util.Map;
import com.example.acceso.model.CuponConvenio;
import com.example.acceso.service.CuponConvenioService;

@Controller
@RequestMapping("/promociones")
public class PromocionController {
    public static final String OPCION_PROMOCIONES = "Descuentos y Promociones";
    private final PromocionService promocionService;
    private final ProductoService productoService;
    private final CategoriaService categoriaService;
    private final CuponConvenioService cuponService;

    public PromocionController(PromocionService promocionService, ProductoService productoService,
                               CategoriaService categoriaService, CuponConvenioService cuponService) {
        this.promocionService = promocionService;
        this.productoService = productoService;
        this.categoriaService = categoriaService;
        this.cuponService = cuponService;
    }

    @GetMapping
    public String listar(HttpSession session, Model model) {
        if (session.getAttribute("usuarioLogeado") == null) return "redirect:/login";
        if (!PermissionUtil.puedeVer(session, OPCION_PROMOCIONES)) return "redirect:/?error=sinPermiso";
        model.addAttribute("promociones", promocionService.listar());
        model.addAttribute("productos", productoService.listarActivos());
        model.addAttribute("categorias", categoriaService.listarTodas());
        model.addAttribute("cupones", cuponService.listar());
        if (!model.containsAttribute("formPromocion")) model.addAttribute("formPromocion", new Promocion());
        PermissionUtil.agregarPermisos(model, session, OPCION_PROMOCIONES, "permisoPromocion");
        return "promociones";
    }

    @PostMapping("/cupones/guardar")
    public String guardarCupon(@ModelAttribute CuponConvenio cupon, HttpSession session, RedirectAttributes ra){
        if(!PermissionUtil.puedeCrear(session, OPCION_PROMOCIONES)){ra.addFlashAttribute("error","No tienes permiso para crear cupones.");return "redirect:/promociones";}
        try{cuponService.guardar(cupon);ra.addFlashAttribute("success","Cupón guardado correctamente.");}catch(IllegalArgumentException e){ra.addFlashAttribute("error",e.getMessage());} return "redirect:/promociones";
    }
    @PostMapping("/cupones/estado/{id}")
    public String estadoCupon(@PathVariable Long id,HttpSession session){if(PermissionUtil.puedeEditar(session,OPCION_PROMOCIONES))cuponService.cambiarEstado(id);return "redirect:/promociones";}

    @PostMapping("/guardar")
    public String guardar(@ModelAttribute("formPromocion") Promocion promocion,
                          @RequestParam(required = false) Long productoId,
                          @RequestParam(required = false) Long categoriaId,
                          HttpSession session, RedirectAttributes ra) {
        boolean permitido = promocion.getId() == null
                ? PermissionUtil.puedeCrear(session, OPCION_PROMOCIONES)
                : PermissionUtil.puedeEditar(session, OPCION_PROMOCIONES);
        if (!permitido) {
            ra.addFlashAttribute("error", "No tienes permiso para guardar promociones.");
            return "redirect:/promociones";
        }
        try {
            promocionService.guardar(promocion, productoId, categoriaId);
            ra.addFlashAttribute("success", "Promocion guardada correctamente.");
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/promociones";
    }

    @PostMapping("/clave")
    public String actualizarClave(@RequestParam String clave, HttpSession session, RedirectAttributes ra) {
        if (!PermissionUtil.puedeEditar(session, OPCION_PROMOCIONES)) {
            ra.addFlashAttribute("error", "No tienes permiso para cambiar la clave.");
            return "redirect:/promociones";
        }
        try {
            promocionService.actualizarClave(clave);
            ra.addFlashAttribute("success", "Clave de autorizacion actualizada.");
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/promociones";
    }

    @PostMapping("/estado/{id}")
    public String cambiarEstado(@PathVariable Long id, HttpSession session, RedirectAttributes ra) {
        if (!PermissionUtil.puedeEditar(session, OPCION_PROMOCIONES)) return "redirect:/?error=sinPermiso";
        promocionService.cambiarEstado(id);
        return "redirect:/promociones";
    }

    @PostMapping("/eliminar/{id}")
    public String eliminar(@PathVariable Long id, HttpSession session, RedirectAttributes ra) {
        if (!PermissionUtil.puedeEliminar(session, OPCION_PROMOCIONES)) return "redirect:/?error=sinPermiso";
        promocionService.eliminar(id);
        return "redirect:/promociones";
    }

    @PostMapping("/validar-clave")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> validarClave(@RequestBody Map<String, String> data, HttpSession session) {
        if (session.getAttribute("usuarioLogeado") == null) {
            return ResponseEntity.status(401).body(Map.of("valida", false));
        }
        return ResponseEntity.ok(Map.of("valida", promocionService.validarClave(data.get("clave"))));
    }
}
