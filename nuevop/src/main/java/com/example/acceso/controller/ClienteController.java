package com.example.acceso.controller;

import com.example.acceso.model.Cliente;
import com.example.acceso.model.Usuario;
import com.example.acceso.service.ClienteService;
import com.example.acceso.util.PermissionUtil;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/clientes")
public class ClienteController {

    @Autowired
    private ClienteService clienteService;

    private static final String OPCION_CLIENTES = "Gestión de Clientes";

    // Métodos Auxiliares para Validar de manera segura la Sesión
    private boolean usuarioNoAutenticado(HttpSession session) {
        return session.getAttribute("usuarioLogeado") == null;
    }

    private void agregarPermisosCliente(Model model, HttpSession session) {
        PermissionUtil.agregarPermisos(model, session, OPCION_CLIENTES, "permisoCliente");
    }

    // listar cliente
    @GetMapping("/listar")
    public String listarClientes(HttpSession session, Model model) {
        if (usuarioNoAutenticado(session)) {
            return "redirect:/login";
        }
        if (!PermissionUtil.puedeVer(session, OPCION_CLIENTES)) {
            return "redirect:/?error=sinPermiso";
        }
        
        // Carga la lista completa de clientes para el render de la tabla
        model.addAttribute("clientes", clienteService.listarTodos());
        agregarPermisosCliente(model, session);
        
        // Inicializa un objeto Cliente vacío para el modal o formulario de creación rápida
        if (!model.containsAttribute("formCliente")) {
            model.addAttribute("formCliente", new Cliente());
        }
        
        return "clientes";
    }

    //GUARDAR / ACTUALIZAR CLIENTE 
    @PostMapping("/guardar")
    public String guardarCliente(@ModelAttribute("formCliente") Cliente cliente, HttpSession session, RedirectAttributes redirectAttributes) {
        if (usuarioNoAutenticado(session)) {
            return "redirect:/login";
        }
        if (cliente.getId() == null && !PermissionUtil.puedeCrear(session, OPCION_CLIENTES)) {
            redirectAttributes.addFlashAttribute("error", "No tienes permiso para crear clientes.");
            return "redirect:/clientes/listar";
        }
        if (cliente.getId() != null && !PermissionUtil.puedeEditar(session, OPCION_CLIENTES)) {
            redirectAttributes.addFlashAttribute("error", "No tienes permiso para editar clientes.");
            return "redirect:/clientes/listar";
        }
        
        // Registra o actualiza el cliente en la base de datos
        clienteService.guardar(cliente);
        redirectAttributes.addFlashAttribute("success", "Cliente guardado correctamente.");
        return "redirect:/clientes/listar";
    }

    //editar cliente
    @GetMapping("/editar/{id}")
    public String editarCliente(@PathVariable("id") Long id, Model model, HttpSession session, RedirectAttributes redirectAttributes) {
        if (usuarioNoAutenticado(session)) {
            return "redirect:/login";
        }
        if (!PermissionUtil.puedeEditar(session, OPCION_CLIENTES)) {
            redirectAttributes.addFlashAttribute("error", "No tienes permiso para editar clientes.");
            return "redirect:/clientes/listar";
        }
        
        // Pasa el objeto cliente seleccionado al formulario de edición
        model.addAttribute("formCliente", clienteService.buscarPorId(id));
        model.addAttribute("clientes", clienteService.listarTodos());
        agregarPermisosCliente(model, session);
        
        return "clientes";
    }

    //eliminar cliente
    @PostMapping("/eliminar/{id}")
    public String eliminarCliente(@PathVariable("id") Long id, HttpSession session, RedirectAttributes redirectAttributes) {
        if (usuarioNoAutenticado(session)) {
            return "redirect:/login";
        }
        if (!PermissionUtil.puedeEliminar(session, OPCION_CLIENTES)) {
            redirectAttributes.addFlashAttribute("error", "No tienes permiso para eliminar clientes.");
            return "redirect:/clientes/listar";
        }

        clienteService.eliminar(id);
        return "redirect:/clientes/listar";
    }
}