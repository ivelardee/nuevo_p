package com.example.acceso.controller;

import com.example.acceso.model.Categoria;
import com.example.acceso.service.CategoriaService;
import com.example.acceso.util.PermissionUtil;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/categorias")
public class CategoriaController {

    @Autowired
    private CategoriaService categoriaService;

    private static final String OPCION_CATEGORIAS = "Gestión de Categorías";

    private void agregarPermisosCategoria(Model model, HttpSession session) {
        PermissionUtil.agregarPermisos(model, session, OPCION_CATEGORIAS, "permisoCategoria");
    }

    @GetMapping("/listar")
    public String listar(HttpSession session, Model model) {
        if (!PermissionUtil.puedeVer(session, OPCION_CATEGORIAS)) {
            return "redirect:/?error=sinPermiso";
        }
        model.addAttribute("categorias", categoriaService.listarTodas());
        agregarPermisosCategoria(model, session);
        
        if (!model.containsAttribute("formCategoria")) {
            model.addAttribute("formCategoria", new Categoria());
        }
        return "categorias";
    }

    @PostMapping("/guardar")
    public String guardar(@ModelAttribute("formCategoria") Categoria categoria, HttpSession session, RedirectAttributes ra) {
        if (categoria.getId() == null && !PermissionUtil.puedeCrear(session, OPCION_CATEGORIAS)) {
            ra.addFlashAttribute("error", "No tienes permiso para crear categorías.");
            return "redirect:/categorias/listar";
        }
        if (categoria.getId() != null && !PermissionUtil.puedeEditar(session, OPCION_CATEGORIAS)) {
            ra.addFlashAttribute("error", "No tienes permiso para editar categorías.");
            return "redirect:/categorias/listar";
        }
        try {
            categoriaService.guardar(categoria);
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("error", e.getMessage());
            return "redirect:/categorias/listar";
        }
        ra.addFlashAttribute("success", "Categoría procesada con éxito.");
        return "redirect:/categorias/listar";
    }

    @GetMapping("/editar/{id}")
    public String editar(@PathVariable("id") Long id, HttpSession session, Model model, RedirectAttributes ra) {
        if (!PermissionUtil.puedeEditar(session, OPCION_CATEGORIAS)) {
            ra.addFlashAttribute("error", "No tienes permiso para editar categorías.");
            return "redirect:/categorias/listar";
        }
        model.addAttribute("formCategoria", categoriaService.buscarPorId(id));
        model.addAttribute("categorias", categoriaService.listarTodas());
        agregarPermisosCategoria(model, session);
        return "categorias";
    }

    @PostMapping("/cambiar-estado/{id}")
    public String cambiarEstado(@PathVariable("id") Long id, HttpSession session, RedirectAttributes ra) {
        if (!PermissionUtil.puedeEditar(session, OPCION_CATEGORIAS)) {
            ra.addFlashAttribute("error", "No tienes permiso para cambiar el estado de categorías.");
            return "redirect:/categorias/listar";
        }
        try {
            Categoria categoria = categoriaService.buscarPorId(id);
            if (categoria != null) {
                categoria.setActivo(!categoria.getActivo());
                categoriaService.guardar(categoria);
                System.out.println("ESTADO DE LA CATEGORÍA CAMBIADO: " + categoria.getNombre() + " - Activo: " + categoria.getActivo());
            }
        } catch (Exception e) {
            System.err.println("ERROR AL CAMBIAR ESTADO: " + e.getMessage());
        }
        return "redirect:/categorias/listar";
    }

    @PostMapping("/eliminar/{id}")
    public String eliminar(@PathVariable("id") Long id, HttpSession session, RedirectAttributes ra) {
        if (!PermissionUtil.puedeEliminar(session, OPCION_CATEGORIAS)) {
            ra.addFlashAttribute("error", "No tienes permiso para eliminar categorías.");
            return "redirect:/categorias/listar";
        }
        categoriaService.eliminar(id);
        return "redirect:/categorias/listar";
    }
}
