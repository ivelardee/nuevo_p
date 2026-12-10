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
        if (session == null) return List.of();
        Object permisos = session.getAttribute("misPermisos");
        if (permisos instanceof List<?>) {
            return ((List<?>) permisos).stream().filter(Permiso.class::isInstance).map(Permiso.class::cast).toList();
        }
        return List.of();
    }
    // Método genérico para verificar permisos de cualquier tipo (ver, crear, editar, eliminar)
    private static boolean tienePermiso(HttpSession session, String opcionNombre, String tipoPermiso) {
        if (esAdministrador(session)) {
            return true;
        }
        for (Permiso permiso : obtenerPermisos(session)) {
            if (permiso != null && permiso.getOpcion() != null && normalizar(opcionNombre).equals(normalizar(permiso.getOpcion().getNombre()))) {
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
    public static boolean esAdministrador(HttpSession session) {
        return session != null && session.getAttribute("usuarioLogeado") instanceof Usuario u && esAdministrador(u);
    }

    public static boolean esAdministrador(Usuario usuario) {
        return usuario != null && usuario.getCliente() == null && !Boolean.TRUE.equals(usuario.getCuentaSucursal())
                && (Boolean.TRUE.equals(usuario.getEsSuperAdmin())
                    || usuario.getPerfil() != null && Boolean.TRUE.equals(usuario.getPerfil().getEsSuperAdmin()));
    }

    private static String normalizar(String value) {
        return value == null ? "" : java.text.Normalizer.normalize(value, java.text.Normalizer.Form.NFD)
            .replaceAll("\\p{M}", "").trim().toLowerCase(java.util.Locale.ROOT);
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
