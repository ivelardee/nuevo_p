package com.example.acceso.controller;

import com.example.acceso.model.Perfil;
import com.example.acceso.model.Opcion;
import com.example.acceso.model.Permiso;
import com.example.acceso.service.PerfilService;
import com.example.acceso.service.PermisoService;
import com.example.acceso.util.PermissionUtil;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.http.ResponseEntity;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Controller
//@RequestMapping para todas las rutas relacionadas con la gestión de perfiles
@RequestMapping("/perfiles")
public class PerfilController {

    @Autowired private PerfilService perfilService;
    @Autowired private PermisoService permisoService;

    private static final String OPCION_PERFILES = "Gestión de Perfiles";

    private void agregarPermisosPerfil(Model model, HttpSession session) {
        PermissionUtil.agregarPermisos(model, session, OPCION_PERFILES, "permisoPerfil");
    }

    // Listar perfiles
    @GetMapping("/listar")
    public String listar(HttpSession session, Model model) {
        if (!PermissionUtil.puedeVer(session, OPCION_PERFILES)) {
            return "redirect:/?error=sinPermiso";
        }
        model.addAttribute("perfiles", perfilService.listarTodos());
        model.addAttribute("opciones", perfilService.listarTodosOpciones());
        agregarPermisosPerfil(model, session);
        
        if (!model.containsAttribute("formPerfil")) {
            model.addAttribute("formPerfil", new Perfil());
        }
        return "perfiles";
    }

   // Guardar o actualizar perfil
    @PostMapping("/guardar")
public String guardar(@ModelAttribute("formPerfil") Perfil perfil, 
                      @RequestParam(value = "opcionesSeleccionadas", required = false) List<Long> opcionesIds,
                      HttpSession session,
                      RedirectAttributes redirectAttributes) {
    
    // 🔥 VALIDAR si se está editando el perfil Administrador
    if (perfil.getId() != null) {
        Perfil perfilExistente = perfilService.buscarPorId(perfil.getId());
        if (perfilExistente != null && Boolean.TRUE.equals(perfilExistente.getEsSuperAdmin())) {
            redirectAttributes.addFlashAttribute("errorMensaje", "No se puede editar el perfil Administrador del sistema.");
            return "redirect:/perfiles/listar";
        }
    }
    
    if (perfil.getId() == null && !PermissionUtil.puedeCrear(session, OPCION_PERFILES)) {
        redirectAttributes.addFlashAttribute("errorMensaje", "No tienes permiso para crear perfiles.");
        return "redirect:/perfiles/listar";
    }
    if (perfil.getId() != null && !PermissionUtil.puedeEditar(session, OPCION_PERFILES)) {
        redirectAttributes.addFlashAttribute("errorMensaje", "No tienes permiso para editar perfiles.");
        return "redirect:/perfiles/listar";
    }
    try {
        Perfil perfilGuardado = perfilService.guardarPerfil(perfil);
        
        if (opcionesIds != null && !opcionesIds.isEmpty()) {
            asignarOpcionesAlPerfil(perfilGuardado, opcionesIds);
        }
        
        redirectAttributes.addFlashAttribute("successMensaje", "Perfil guardado correctamente");
        return "redirect:/perfiles/listar";
    } catch (Exception e) {
        redirectAttributes.addFlashAttribute("errorMensaje", "Error al guardar el perfil: " + e.getMessage());
        return "redirect:/perfiles/listar";
    }
}

    // Método auxiliar para asignar opciones a un perfil, eliminando primero los permisos anteriores
    private void asignarOpcionesAlPerfil(Perfil perfil, List<Long> opcionesIds) {
    // 1. Eliminar permisos anteriores físicamente
    List<Permiso> permisosActuales = permisoService.listarPorPerfil(perfil);
    for (Permiso p : permisosActuales) {
        permisoService.eliminarPermiso(p.getId());
    }
    
    // 2. Limpiar la lista en el objeto perfil para evitar datos huerfanos en memoria
    perfil.getPermisos().clear(); 

    // 3. Crear nuevos permisos
    for (Long opcionId : opcionesIds) {
        // Es mejor obtener la opción real del sistema
        Opcion opcion = perfilService.listarTodosOpciones().stream()
                .filter(o -> o.getId().equals(opcionId))
                .findFirst()
                .orElse(null);

        if (opcion != null) {
            Permiso permiso = new Permiso();
            permiso.setPerfil(perfil);
            permiso.setOpcion(opcion);
            permiso.setPuedeVer(true); // Valor por defecto
            
            permisoService.guardarPermiso(permiso);
        }
    }
}

    // Cargar perfil para edición
    @GetMapping("/editar/{id}")
    public String editar(@PathVariable Long id, HttpSession session, Model model, RedirectAttributes redirectAttributes) {
        if (!PermissionUtil.puedeEditar(session, OPCION_PERFILES)) {
            redirectAttributes.addFlashAttribute("errorMensaje", "No tienes permiso para editar perfiles.");
            return "redirect:/perfiles/listar";
        }
        Perfil perfil = perfilService.buscarPorId(id);
        if (perfil == null) {
            return "redirect:/perfiles/listar";
        }
        model.addAttribute("formPerfil", perfil);
        model.addAttribute("perfiles", perfilService.listarTodos());
        model.addAttribute("opciones", perfilService.listarTodosOpciones());
        agregarPermisosPerfil(model, session);
        return "perfiles";
    }

    // API: Obtener opciones de un perfil
    @GetMapping("/api/{id}/opciones")
    @ResponseBody
    public ResponseEntity<List<Long>> obtenerOpcionesDelPerfil(@PathVariable Long id, HttpSession session) {
        if (!PermissionUtil.puedeVer(session, OPCION_PERFILES)) {
            return ResponseEntity.status(403).build();
        }
        Perfil perfil = perfilService.buscarPorId(id);
        if (perfil == null) {
            return ResponseEntity.notFound().build();
        }

        List<Long> opcionesIds = permisoService.listarPorPerfil(perfil)
                .stream()
                .map(p -> p.getOpcion().getId())
                .collect(Collectors.toList());

        return ResponseEntity.ok(opcionesIds);
    }

   // API: Obtener todas las opciones disponibles en el sistema
    @GetMapping("/api/opciones")
    @ResponseBody
    public ResponseEntity<List<Opcion>> obtenerTodasLasOpciones() {
        List<Opcion> opciones = perfilService.listarTodosOpciones();
        return ResponseEntity.ok(opciones);
    }

    // API: Obtener permisos de un perfil
    @GetMapping("/api/{id}/permisos")
    @ResponseBody
    public ResponseEntity<List<Permiso>> obtenerPermisosDelPerfil(@PathVariable Long id, HttpSession session) {
        if (!PermissionUtil.puedeVer(session, OPCION_PERFILES)) {
            return ResponseEntity.status(403).build();
        }
        Perfil perfil = perfilService.buscarPorId(id);
        if (perfil == null) {
            return ResponseEntity.notFound().build();
        }

        List<Permiso> permisos = permisoService.listarPorPerfil(perfil);
        return ResponseEntity.ok(permisos);
    }

    // API: Guardar todos los permisos de un perfil (edición masiva)
    @PostMapping("/permisos/guardar-todos")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> guardarTodosLosPermisos(@RequestBody Map<String, Object> datos, HttpSession session) {
        if (!PermissionUtil.puedeEditar(session, OPCION_PERFILES)) {
            return ResponseEntity.status(403).body(Map.of("success", false, "mensaje", "No tienes permiso para editar permisos."));
        }
        try {
            Long perfilId = parseLong(datos.get("perfilId"));
            List<Map<String, Object>> permisos = (List<Map<String, Object>>) datos.get("permisos");

            Perfil perfil = perfilService.buscarPorId(perfilId);
            if (perfil == null) {
                return ResponseEntity.ok(Map.of("success", false, "mensaje", "Perfil no encontrado"));
            }

            // Eliminar permisos antiguos
            List<Permiso> permisosActuales = permisoService.listarPorPerfil(perfil);
            for (Permiso p : permisosActuales) {
                permisoService.eliminarPermiso(p.getId());
            }

            // Agrupar permisos por opción
            Map<Long, Map<String, Boolean>> permisosAgrupados = new java.util.HashMap<>();
            
            if (permisos != null) {
                for (Map<String, Object> perm : permisos) {
                    Long opcionId = parseLong(perm.get("opcionId"));
                    String tipoPermiso = (String) perm.get("permiso");
                    
                    permisosAgrupados.putIfAbsent(opcionId, new java.util.HashMap<>());
                    permisosAgrupados.get(opcionId).put(tipoPermiso, true);
                }

                // Crear permisos consolidados
                for (Map.Entry<Long, Map<String, Boolean>> entry : permisosAgrupados.entrySet()) {
                    Long opcionId = entry.getKey();
                    Map<String, Boolean> perfsDeOp = entry.getValue();

                    // CORRECCIÓN: Obtener la Opcion real de la base de datos
                    Opcion opcion = perfilService.buscarOpcionPorId(opcionId);
                    if (opcion == null) {
                        System.err.println("OPCIÓN NO ENCONTRADA: " + opcionId);
                        continue; // Saltar si la opción no existe
                    }

                    Permiso permiso = new Permiso();
                    permiso.setPerfil(perfil);
                    permiso.setOpcion(opcion);
                    permiso.setPuedeVer(perfsDeOp.getOrDefault("ver", false));
                    permiso.setPuedeCrear(perfsDeOp.getOrDefault("crear", false));
                    permiso.setPuedeEditar(perfsDeOp.getOrDefault("editar", false));
                    permiso.setPuedeEliminar(perfsDeOp.getOrDefault("eliminar", false));

                    permisoService.guardarPermiso(permiso);
                }
            }

            System.out.println("PERMISOS GUARDADOS PARA PERFIL: " + perfil.getNombre());
            return ResponseEntity.ok(Map.of("success", true, "mensaje", "Permisos guardados correctamente"));
        } catch (Exception e) {
            System.err.println("ERROR AL GUARDAR PERMISOS: " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.ok(Map.of("success", false, "mensaje", e.getMessage()));
        }
    }

    private Long parseLong(Object value) {
        if (value instanceof Number number) {
            return number.longValue();
        }
        if (value instanceof String text && !text.isBlank()) {
            try {
                return Long.valueOf(text.trim());
            } catch (NumberFormatException ignored) {
            }
        }
        throw new IllegalArgumentException("Valor de ID inválido: " + value);
    }

    /**
     * Eliminar perfil
     */
    @PostMapping("/eliminar/{id}")
public String eliminar(@PathVariable Long id, HttpSession session, RedirectAttributes redirectAttributes) {
    if (!PermissionUtil.puedeEliminar(session, OPCION_PERFILES)) {
        redirectAttributes.addFlashAttribute("errorMensaje", "No tienes permiso para eliminar perfiles.");
        return "redirect:/perfiles/listar";
    }
    try {
        Perfil perfil = perfilService.buscarPorId(id);
        // 🔥 VALIDAR que no sea el perfil Administrador
        if (perfil != null && Boolean.TRUE.equals(perfil.getEsSuperAdmin())) {
            redirectAttributes.addFlashAttribute("errorMensaje", "No se puede eliminar el perfil Administrador del sistema.");
            return "redirect:/perfiles/listar";
        }
        perfilService.eliminarPerfil(id);
        redirectAttributes.addFlashAttribute("successMensaje", "Perfil eliminado correctamente");
    } catch (Exception e) {
        redirectAttributes.addFlashAttribute("errorMensaje", "No se pudo eliminar el perfil: " + e.getMessage());
    }
    return "redirect:/perfiles/listar";
}

    // Cambiar estado del perfil (activo/inactivo)
    @PostMapping("/toggle-estado/{id}")
@ResponseBody
public ResponseEntity<Map<String, Object>> toggleEstado(@PathVariable Long id, HttpSession session) {
    if (!PermissionUtil.puedeEditar(session, OPCION_PERFILES)) {
        return ResponseEntity.status(403).body(Map.of("success", false, "mensaje", "No tienes permiso para cambiar el estado del perfil."));
    }
    try {
        Perfil perfil = perfilService.buscarPorId(id);
        if (perfil == null) {
            return ResponseEntity.ok(Map.of("success", false, "mensaje", "Perfil no encontrado"));
        }
        // 🔥 VALIDAR que no sea el perfil Administrador
        if (Boolean.TRUE.equals(perfil.getEsSuperAdmin())) {
            return ResponseEntity.ok(Map.of("success", false, "mensaje", "No se puede desactivar el perfil Administrador del sistema."));
        }
        perfil = perfilService.cambiarEstado(id);
        return ResponseEntity.ok(Map.of("success", true, "mensaje", "Estado actualizado", "activo", perfil.getActivo()));
    } catch (Exception e) {
        return ResponseEntity.ok(Map.of("success", false, "mensaje", e.getMessage()));
    }
}
    // Ver permisos de un perfil
    @GetMapping("/permisos/{id}")
    public String verPermisos(@PathVariable Long id, HttpSession session, Model model) {
        if (!PermissionUtil.puedeVer(session, OPCION_PERFILES)) {
            return "redirect:/?error=sinPermiso";
        }
        Perfil perfil = perfilService.buscarPorId(id);
        if (perfil == null) {
            return "redirect:/perfiles/listar";
        }

        List<Opcion> opciones = perfilService.listarTodosOpciones();
        List<Permiso> permisos = permisoService.listarPorPerfil(perfil);

        model.addAttribute("perfil", perfil);
        model.addAttribute("opciones", opciones);
        model.addAttribute("permisos", permisos);
        
        return "permisos-perfil";
    }

    // Guardar cambios en permisos individuales de un perfil
    @PostMapping("/permisos/guardar")
    public String guardarPermiso(
            @RequestParam Long perfilId,
            @RequestParam Long opcionId,
            @RequestParam(required = false) Boolean puedeVer,
            @RequestParam(required = false) Boolean puedeCrear,
            @RequestParam(required = false) Boolean puedeEditar,
            @RequestParam(required = false) Boolean puedeEliminar,
            HttpSession session) {
        if (!PermissionUtil.puedeEditar(session, OPCION_PERFILES)) {
            return "redirect:/?error=sinPermiso";
        }

        try {
            Perfil perfil = perfilService.buscarPorId(perfilId);
            Opcion opcion = new Opcion();
            opcion.setId(opcionId);

            var permiso = permisoService.buscarPorPerfilYOpcion(perfil, opcion)
                    .orElseGet(() -> {
                        Permiso nuevo = new Permiso();
                        nuevo.setPerfil(perfil);
                        nuevo.setOpcion(opcion);
                        return nuevo;
                    });

            permiso.setPuedeVer(puedeVer != null && puedeVer);
            permiso.setPuedeCrear(puedeCrear != null && puedeCrear);
            permiso.setPuedeEditar(puedeEditar != null && puedeEditar);
            permiso.setPuedeEliminar(puedeEliminar != null && puedeEliminar);

            permisoService.guardarPermiso(permiso);
            System.out.println("PERMISO GUARDADO PARA: " + perfil.getNombre() + " - " + opcion.getNombre());

        } catch (Exception e) {
            System.err.println("ERROR AL GUARDAR PERMISO: " + e.getMessage());
        }

        return "redirect:/perfiles/permisos/" + perfilId;
    }

    // Eliminar un permiso específico de un perfil
    @PostMapping("/permisos/eliminar/{id}")
    public String eliminarPermiso(@PathVariable Long id, @RequestParam Long perfilId) {
        try {
            permisoService.eliminarPermiso(id);
            System.out.println("PERMISO ELIMINADO: ID " + id);
        } catch (Exception e) {
            System.err.println("ERROR AL ELIMINAR PERMISO: " + e.getMessage());
        }
        return "redirect:/perfiles/permisos/" + perfilId;
    }
}
