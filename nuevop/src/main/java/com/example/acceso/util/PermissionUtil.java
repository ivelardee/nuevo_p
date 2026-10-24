package com.example.acceso.util;

import com.example.acceso.model.Permiso;
import com.example.acceso.model.Usuario;
import jakarta.servlet.http.HttpSession;
import org.springframework.ui.Model;

import java.util.List;

public final class PermissionUtil {

    private PermissionUtil() {
        
    }

    @SuppressWarnings("unchecked")
    // Método para obtener la lista de permisos desde la sesión de manera segura
    private static List<Permiso> obtenerPermisos(HttpSession session) {
        Object permisos = session.getAttribute("misPermisos");
        if (permisos instanceof List<?>) {
            return (List<Permiso>) permisos;
        }
        return List.of();
    }
    // Método genérico para verificar permisos de cualquier tipo (ver, crear, editar, eliminar)
    private static boolean tienePermiso(HttpSession session, String opcionNombre, String tipoPermiso) {
        if (esAdministrador(session)) {
            return true;
        }
        for (Permiso permiso : obtenerPermisos(session)) {
            if (permiso != null && permiso.getOpcion() != null && opcionNombre.equals(permiso.getOpcion().getNombre())) {
                return switch (tipoPermiso) {
                    case "ver" -> permiso.isPuedeVer();
                    case "crear" -> permiso.isPuedeCrear();
                    case "editar" -> permiso.isPuedeEditar();
                    case "eliminar" -> permiso.isPuedeEliminar();
                    default -> false;
                };
            }
        }
        return false;
    }
    // Método para verificar si el usuario tiene perfil de administrador
    private static boolean esAdministrador(HttpSession session) {
        Object usuarioObj = session.getAttribute("usuarioLogeado");
        if (usuarioObj instanceof Usuario usuario && usuario.getPerfil() != null) {
            return "administrador".equalsIgnoreCase(usuario.getPerfil().getNombre());
        }
        return false;
    }

    public static boolean puedeVer(HttpSession session, String opcionNombre) {
        return tienePermiso(session, opcionNombre, "ver");
    }

    public static boolean puedeCrear(HttpSession session, String opcionNombre) {
        return tienePermiso(session, opcionNombre, "crear");
    }

    public static boolean puedeEditar(HttpSession session, String opcionNombre) {
        return tienePermiso(session, opcionNombre, "editar");
    }

    public static boolean puedeEliminar(HttpSession session, String opcionNombre) {
        return tienePermiso(session, opcionNombre, "eliminar");
    }


// Método para agregar atributos de permisos al modelo de manera genérica
    public static void agregarPermisos(Model model, HttpSession session, String opcionNombre, String prefix) {
        model.addAttribute(prefix + "Ver", puedeVer(session, opcionNombre));
        model.addAttribute(prefix + "Crear", puedeCrear(session, opcionNombre));
        model.addAttribute(prefix + "Editar", puedeEditar(session, opcionNombre));
        model.addAttribute(prefix + "Eliminar", puedeEliminar(session, opcionNombre));
    }
}
