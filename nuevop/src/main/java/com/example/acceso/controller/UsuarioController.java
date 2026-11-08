package com.example.acceso.controller;

import com.example.acceso.model.Usuario;
import com.example.acceso.model.Perfil;
import com.example.acceso.service.UsuarioService;
import com.example.acceso.service.PerfilService;
import com.example.acceso.service.UbicacionInventarioService;
import com.example.acceso.util.PermissionUtil;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Base64;

@Controller

// Controlador para la gestión de usuarios (CRUD)
@RequestMapping("/usuarios")
public class UsuarioController {

    @Autowired private UsuarioService usuarioService;
    @Autowired private PerfilService perfilService;
    @Autowired private UbicacionInventarioService ubicacionInventarioService;

    @ModelAttribute("ubicacionesInventario")
    public Object ubicacionesInventario() {
        return ubicacionInventarioService.listar().stream().filter(u -> Boolean.TRUE.equals(u.getActivo())).toList();
    }

    @Value("${file.upload-dir-usuarios}")
    private String uploadDirUsuarios;

    private static final String OPCION_USUARIOS = "Gestión de Usuarios";

    private void agregarPermisosUsuario(Model model, HttpSession session) {
        PermissionUtil.agregarPermisos(model, session, OPCION_USUARIOS, "permisoUsuario");
    }

        // Listar usuarios
    @GetMapping("/listar")
    public String listar(HttpSession session, Model model) {
        if (!PermissionUtil.puedeVer(session, OPCION_USUARIOS)) {
            return "redirect:/?error=sinPermiso";
        }

        model.addAttribute("usuarios", usuarioService.listarUsuarios());
        model.addAttribute("perfiles", perfilService.listarTodos());
        agregarPermisosUsuario(model, session);
        
        if (!model.containsAttribute("formUsuario")) {
            Usuario nuevoUsuario = new Usuario();
            nuevoUsuario.setPerfil(new Perfil()); // 👈 EVITA EL ERROR 500: Inicializa el perfil para Thymeleaf
            try { nuevoUsuario.setUbicacionInventario(ubicacionInventarioService.almacenGeneral()); } catch (Exception ignored) { }
            model.addAttribute("formUsuario", nuevoUsuario);
        }
        return "usuarios";
    }

    // Guardar o actualizar usuario
    // Guardar o actualizar usuario
@PostMapping("/guardar")
public String guardar(@ModelAttribute("formUsuario") Usuario usuario,
                      @RequestParam(value = "perfil.id", required = false) Long perfilId,
                      @RequestParam(value = "clave", required = false) String claveFormulario,
                      @RequestParam(value = "fotoBase64", required = false) String fotoBase64,
                      HttpSession session,
                      Model model,
                      RedirectAttributes redirectAttributes) {
    if (usuario.getId() == null && !PermissionUtil.puedeCrear(session, OPCION_USUARIOS)) {
        redirectAttributes.addFlashAttribute("errorMensaje", "No tienes permiso para crear usuarios.");
        return "redirect:/usuarios/listar";
    }
    if (usuario.getId() != null && !PermissionUtil.puedeEditar(session, OPCION_USUARIOS)) {
        redirectAttributes.addFlashAttribute("errorMensaje", "No tienes permiso para editar usuarios.");
        return "redirect:/usuarios/listar";
    }

    // Validar foto obligatoria para usuarios nuevos
    if (usuario.getId() == null && (fotoBase64 == null || fotoBase64.isEmpty())) {
        model.addAttribute("errorMensaje", "La foto del usuario es obligatoria.");
        model.addAttribute("usuarios", usuarioService.listarUsuarios());
        model.addAttribute("perfiles", perfilService.listarTodos());
        agregarPermisosUsuario(model, session);
        return "usuarios";
    }

    try {
        // Si se sube una nueva imagen, eliminar todas las fotos anteriores de la carpeta
        if (fotoBase64 != null && !fotoBase64.isEmpty() && usuario.getId() != null) {
            try {
                Path carpetaUsuario = Paths.get(uploadDirUsuarios, "ID_" + usuario.getId());
                if (Files.exists(carpetaUsuario)) {
                    Files.walk(carpetaUsuario, 1)
                        .filter(Files::isRegularFile)
                        .forEach(archivo -> {
                            try {
                                Files.delete(archivo);
                                System.out.println("DEBUG - Archivo eliminado: " + archivo);
                            } catch (IOException e) {
                                System.err.println("ERROR al eliminar archivo: " + e.getMessage());
                            }
                        });
                }
            } catch (Exception e) {
                System.err.println("ERROR al limpiar carpeta de usuario: " + e.getMessage());
                e.printStackTrace();
            }
        }

        // Recuperar datos existentes si es edición
        Usuario usuarioExistente = null;
        if (usuario.getId() != null) {
            usuarioExistente = usuarioService.buscarPorId(usuario.getId());
        }

        // 1. Asignar el perfil seleccionado de forma manual y segura
        if (perfilId != null) {
            Perfil perfilAsociado = perfilService.buscarPorId(perfilId);
            usuario.setPerfil(perfilAsociado);
        }

        // 2. Manejo de contraseña - CORREGIDO
        
        // Para usuarios NUEVOS: la contraseña es OBLIGATORIA
        if (usuario.getId() == null) {
            // Es un usuario nuevo, validar que tenga contraseña
            if (claveFormulario == null || claveFormulario.trim().isEmpty()) {
                model.addAttribute("errorMensaje", "La contraseña es obligatoria para nuevos usuarios.");
                model.addAttribute("usuarios", usuarioService.listarUsuarios());
                model.addAttribute("perfiles", perfilService.listarTodos());
                agregarPermisosUsuario(model, session);
                model.addAttribute("formUsuario", usuario);
                return "usuarios";
            }
            // Asignar la contraseña para que el servicio la hashee
            usuario.setClave(claveFormulario);
        } 
        else {
            // Es EDICIÓN de usuario existente
            if (claveFormulario != null && !claveFormulario.trim().isEmpty()) {
                // Nueva contraseña proporcionada - el servicio la hasheará
                usuario.setClave(claveFormulario);
            } else if (usuarioExistente != null) {
                // No se proporcionó nueva contraseña, mantener la existente
                usuario.setClave(null); // El servicio mantendrá la contraseña actual
            }
        }

        // 3. Preservar foto anterior si no se carga una nueva
        if ((fotoBase64 == null || fotoBase64.isEmpty()) && usuarioExistente != null && usuarioExistente.getFoto() != null) {
            usuario.setFoto(usuarioExistente.getFoto());
        }

        // 4. Guardar usuario primero para obtener su ID
        usuarioService.guardarUsuario(usuario);

        // 5. Procesar la foto si existe
        if (fotoBase64 != null && !fotoBase64.isEmpty()) {
            try {
                String directorio = uploadDirUsuarios + "ID_" + usuario.getId();
                Path rutaDirectorio = Paths.get(directorio);
                if (!Files.exists(rutaDirectorio)) {
                    Files.createDirectories(rutaDirectorio);
                }
                String base64Image = fotoBase64.split(",")[1];
                byte[] imageBytes = Base64.getDecoder().decode(base64Image);
                String nombreArchivo = "usuario_" + System.currentTimeMillis() + ".png";
                Path rutaArchivo = Paths.get(directorio + "/" + nombreArchivo);
                Files.write(rutaArchivo, imageBytes);
                usuario.setFoto(nombreArchivo);
                usuarioService.guardarUsuario(usuario);
            } catch (Exception e) {
                e.printStackTrace();
                model.addAttribute("errorMensaje", "Error al procesar la imagen.");
                model.addAttribute("usuarios", usuarioService.listarUsuarios());
                model.addAttribute("perfiles", perfilService.listarTodos());
                agregarPermisosUsuario(model, session);
                return "usuarios";
            }
        }

        redirectAttributes.addFlashAttribute("success", "Usuario guardado correctamente.");
        return "redirect:/usuarios/listar";

    } catch (IllegalArgumentException e) {
        model.addAttribute("errorMensaje", e.getMessage());
        model.addAttribute("usuarios", usuarioService.listarUsuarios());
        model.addAttribute("perfiles", perfilService.listarTodos());
        agregarPermisosUsuario(model, session);
        model.addAttribute("formUsuario", usuario);
        return "usuarios";

    } catch (org.springframework.dao.DataIntegrityViolationException e) {
        // Convertir excepción de BD a mensaje amigable
        String mensaje = "Error al guardar el usuario.";
        
        String errorDb = e.getMessage() != null ? e.getMessage() : "";
        if (errorDb.contains("usuario") || errorDb.contains("username")) {
            mensaje = "El nombre de usuario ya existe. Por favor, elige otro.";
        } else if (errorDb.contains("correo") || errorDb.contains("email")) {
            mensaje = "El correo electrónico ya está registrado. Por favor, usa otro.";
        } else if (errorDb.contains("Duplicate")) {
            mensaje = "Este registro ya existe en el sistema.";
        }
        
        System.err.println("ERROR DE INTEGRIDAD DE DATOS: " + mensaje);
        model.addAttribute("errorMensaje", mensaje);
        model.addAttribute("usuarios", usuarioService.listarUsuarios());
        model.addAttribute("perfiles", perfilService.listarTodos());
        agregarPermisosUsuario(model, session);
        model.addAttribute("formUsuario", usuario);
        return "usuarios";

    } catch (Exception e) {
        // Imprime la traza completa en la terminal
        System.err.println("ERROR AL INTENTAR GUARDAR: " + e.getMessage());
        e.printStackTrace();
        
        // Mostrar error en la misma página
        model.addAttribute("errorMensaje", "Ocurrió un error al guardar el usuario. Intenta de nuevo.");
        model.addAttribute("usuarios", usuarioService.listarUsuarios());
        model.addAttribute("perfiles", perfilService.listarTodos());
        agregarPermisosUsuario(model, session);
        model.addAttribute("formUsuario", usuario);
        return "usuarios";
    }
}

    // Editar usuario
    @GetMapping("/editar/{id}")
    public String editar(@PathVariable Long id, HttpSession session, Model model, RedirectAttributes redirectAttributes) {
        if (!PermissionUtil.puedeEditar(session, OPCION_USUARIOS)) {
            redirectAttributes.addFlashAttribute("errorMensaje", "No tienes permiso para editar usuarios.");
            return "redirect:/usuarios/listar";
        }

        Usuario usuario = usuarioService.buscarPorId(id);
        if (usuario != null) {
            // Si el usuario editado no tiene perfil, le instanciamos uno vacío para que el select no falle
            if (usuario.getPerfil() == null) {
                usuario.setPerfil(new Perfil());
            }
            if (usuario.getUbicacionInventario() == null) {
                usuario.setUbicacionInventario(ubicacionInventarioService.almacenGeneral());
            }
            model.addAttribute("usuarios", usuarioService.listarUsuarios());
            model.addAttribute("perfiles", perfilService.listarTodos());
            agregarPermisosUsuario(model, session);
            model.addAttribute("formUsuario", usuario);
            return "usuarios";
        }
        return "redirect:/usuarios/listar";
    }

    // Eliminar usuario

    @PostMapping("/eliminar/{id}")
public String eliminar(@PathVariable Long id, HttpSession session, RedirectAttributes redirectAttributes) {
    if (!PermissionUtil.puedeEliminar(session, OPCION_USUARIOS)) {
        redirectAttributes.addFlashAttribute("errorMensaje", "No tienes permiso para eliminar usuarios.");
        return "redirect:/usuarios/listar";
    }
    try {
        Usuario usuario = usuarioService.buscarPorId(id);
        // ⬇️ SOLO ESTAS 3 LÍNEAS NUEVAS
        if (usuario != null && Boolean.TRUE.equals(usuario.getEsSuperAdmin())) {
            redirectAttributes.addFlashAttribute("errorMensaje", "No se puede eliminar el administrador del sistema.");
            return "redirect:/usuarios/listar";
        }
        usuarioService.eliminarUsuario(id);
    } catch (Exception e) {
        redirectAttributes.addFlashAttribute("errorMensaje", "No se pudo eliminar el usuario.");
    }
    return "redirect:/usuarios/listar";
}

    // Cambiar estado activo/inactivo del usuario
    @PostMapping("/cambiar-estado/{id}")
public String cambiarEstado(@PathVariable Long id, HttpSession session, RedirectAttributes redirectAttributes) {
    if (!PermissionUtil.puedeEditar(session, OPCION_USUARIOS)) {
        redirectAttributes.addFlashAttribute("errorMensaje", "No tienes permiso para cambiar el estado de usuarios.");
        return "redirect:/usuarios/listar";
    }
    try {
        Usuario usuario = usuarioService.buscarPorId(id);
        if (usuario != null) {
            // ⬇️ SOLO ESTAS 3 LÍNEAS NUEVAS
            if (Boolean.TRUE.equals(usuario.getEsSuperAdmin())) {
                redirectAttributes.addFlashAttribute("errorMensaje", "No se puede desactivar al administrador del sistema.");
                return "redirect:/usuarios/listar";
            }
            usuario.setActivo(!usuario.getActivo());
            usuarioService.guardarUsuario(usuario);
        }
    } catch (Exception e) {
        System.err.println("ERROR AL CAMBIAR ESTADO: " + e.getMessage());
    }
    return "redirect:/usuarios/listar";
}

    public boolean validarClave(Long id, String claveIngresada) {
        Usuario u = usuarioService.buscarPorId(id);
        if (u != null && u.getClave() != null) {
            return u.getClave().equals(claveIngresada);
        }
        return false;
    }
}
