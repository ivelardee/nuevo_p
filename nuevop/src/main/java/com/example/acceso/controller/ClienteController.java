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

    @Autowired private com.example.acceso.service.ApiService apiService;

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

    @GetMapping("/buscar-documento/{documento}")
    @ResponseBody
    public org.springframework.http.ResponseEntity<java.util.Map<String, Object>> buscarDocumento(
            @PathVariable String documento, HttpSession session) {
        if (usuarioNoAutenticado(session)) return org.springframework.http.ResponseEntity.status(401).body(java.util.Map.of("error", true, "mensaje", "Inicia sesion para consultar el documento."));
        if (!PermissionUtil.puedeCrear(session, OPCION_CLIENTES) && !PermissionUtil.puedeEditar(session, OPCION_CLIENTES))
            return org.springframework.http.ResponseEntity.status(403).body(java.util.Map.of("error", true, "mensaje", "No tienes permiso para registrar o editar clientes."));
        try {
            return org.springframework.http.ResponseEntity.ok(consultarDocumentoValidado(documento, session));
        } catch (IllegalArgumentException e) {
            return org.springframework.http.ResponseEntity.badRequest().body(java.util.Map.of("error", true, "mensaje", e.getMessage()));
        }
    }

    private record ValidacionDocumento(String nombre, long vence) implements java.io.Serializable {}
    private static final String CACHE_DOCUMENTOS = ClienteController.class.getName()+".documentos";
    @SuppressWarnings("unchecked")
    private java.util.Map<String, Object> consultarDocumentoValidado(String documento, HttpSession session) {
        if (documento == null || !documento.matches("[0-9]{8}|[0-9]{11}"))
            throw new IllegalArgumentException("Ingresa un DNI de 8 digitos o RUC de 11 digitos.");
        Cliente local = clienteService.buscarPorDocumento(documento);
        if(local != null && local.getNombre()!=null && !local.getNombre().isBlank())
            return java.util.Map.of("nombre_completo",local.getNombre(),"origen","BD");
        synchronized(session) {
            if(session.getAttribute(CACHE_DOCUMENTOS) instanceof java.util.Map<?,?> cache) {
                var validacion=((java.util.Map<String,ValidacionDocumento>)cache).get(documento);
                if(validacion!=null && validacion.vence()>System.currentTimeMillis())
                    return java.util.Map.of("nombre_completo",validacion.nombre(),"origen","API");
            }
        }
        var datos = apiService.consultarDocumento(documento);
        if (datos == null || Boolean.TRUE.equals(datos.get("error")))
            throw new IllegalArgumentException(datos == null ? "No se pudo consultar el documento." : String.valueOf(datos.getOrDefault("mensaje", "No se pudo consultar el documento.")));
        Object nombre = datos.get("nombre_completo");
        if (nombre == null || nombre.toString().isBlank())
            throw new IllegalArgumentException("No se encontraron datos validos para este documento.");
        synchronized(session) {
            java.util.Map<String,ValidacionDocumento> cache;
            if(session.getAttribute(CACHE_DOCUMENTOS) instanceof java.util.Map<?,?> existente)
                cache=(java.util.Map<String,ValidacionDocumento>)existente;
            else { cache=new java.util.LinkedHashMap<>();session.setAttribute(CACHE_DOCUMENTOS,cache); }
            cache.entrySet().removeIf(e->e.getValue().vence()<=System.currentTimeMillis());
            if(cache.size()>=20)cache.remove(cache.keySet().iterator().next());
            cache.put(documento,new ValidacionDocumento(nombre.toString().trim(),System.currentTimeMillis()+600_000));
        }
        return java.util.Map.of("nombre_completo",nombre.toString().trim(),"origen","API");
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
        
        try {
            String documento = cliente.getDocumento() == null ? "" : cliente.getDocumento().trim();
            Cliente existente = clienteService.buscarPorDocumento(documento);
            if (existente != null && !java.util.Objects.equals(existente.getId(), cliente.getId()))
                throw new IllegalArgumentException("Ya existe un cliente con ese documento.");
            Cliente persistido = cliente.getId()==null ? null : clienteService.buscarPorId(cliente.getId());
            if(cliente.getId()!=null && persistido==null)throw new IllegalArgumentException("Cliente no encontrado.");
            String nombre = persistido!=null && documento.equals(persistido.getDocumento())
                    ? persistido.getNombre() : consultarDocumentoValidado(documento,session).get("nombre_completo").toString();
            cliente.setDocumento(documento);
            cliente.setNombre(nombre);
            if(persistido!=null)cliente.setEstado(persistido.getEstado());
            clienteService.guardar(cliente);
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
            redirectAttributes.addFlashAttribute("formCliente", cliente);
            return "redirect:/clientes/listar";
        }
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