// src/main/java/com/example/acceso/controller/ConfiguracionController.java
package com.example.acceso.controller;

import com.example.acceso.model.Slider;
import com.example.acceso.model.LogoConfig;
import com.example.acceso.service.SliderService;
import com.example.acceso.service.LogoConfigService;
import com.example.acceso.util.PermissionUtil;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;
import java.util.stream.Stream;

@Controller
@RequestMapping("/configuracion")
public class ConfiguracionController {

    @Autowired private com.example.acceso.service.ContenidoInicioService contenidoInicioService;
    @Autowired private SliderService sliderService;
    @Autowired private LogoConfigService logoConfigService;

    @Value("${file.upload-dir-slider}")
    private String uploadDirSlider;

    @Value("${file.upload-dir-logo}")
    private String uploadDirLogo;

    private static final String OPCION_CONFIG = "Gestión Slider y Logo";

    @GetMapping("/gestion")
    public String gestion(HttpSession session, Model model) throws IOException {
        if (!PermissionUtil.puedeVer(session, OPCION_CONFIG)) {
            return "redirect:/?error=sinPermiso";
        }
        LogoConfig logoConfig = logoConfigService.obtenerConfig();
        model.addAttribute("sliders", sliderService.listarTodos());
        model.addAttribute("logoConfig", logoConfig);
        model.addAttribute("logoDisponible", logoExiste(logoConfig));
        model.addAttribute("permisoConfigVer", PermissionUtil.puedeVer(session, OPCION_CONFIG));
        model.addAttribute("permisoConfigCrear", PermissionUtil.puedeCrear(session, OPCION_CONFIG));
        model.addAttribute("permisoConfigEditar", PermissionUtil.puedeEditar(session, OPCION_CONFIG));
        model.addAttribute("permisoConfigEliminar", PermissionUtil.puedeEliminar(session, OPCION_CONFIG));
        model.addAttribute("contenido", contenidoInicioService.leer());
        model.addAttribute("gruposTextosInicio", contenidoInicioService.gruposTextos());
        if (session.getAttribute("inicioToken") == null) {
            session.setAttribute("inicioToken", UUID.randomUUID().toString());
        }
        return "configuracion";
    }

    @PostMapping("/slider/guardar")
    public String guardarSlider(@ModelAttribute Slider slider,
                                @RequestParam("imagen") MultipartFile imagen,
                                HttpSession session,
                                RedirectAttributes ra) {
        if (!PermissionUtil.puedeCrear(session, OPCION_CONFIG) && slider.getId() == null) {
            ra.addFlashAttribute("error", "No tienes permiso para agregar slides.");
            return "redirect:/configuracion/gestion";
        }
        if (!PermissionUtil.puedeEditar(session, OPCION_CONFIG) && slider.getId() != null) {
            ra.addFlashAttribute("error", "No tienes permiso para editar slides.");
            return "redirect:/configuracion/gestion";
        }

        try {
            slider.setEnlace(normalizarEnlace(slider.getEnlace()));
            if (slider.getId() != null) {
                Slider existente = sliderService.buscarPorId(slider.getId());
                if (existente != null) {
                    if (imagen.isEmpty()) slider.setRutaImagen(existente.getRutaImagen());
                    if (slider.getActivo() == null) slider.setActivo(existente.getActivo());
                }
            }
            if (!imagen.isEmpty()) {
                Path uploadPath = Paths.get(uploadDirSlider).toAbsolutePath().normalize();
                if (!Files.exists(uploadPath)) {
                    Files.createDirectories(uploadPath);
                }
                String extension = "";
                String originalFilename = imagen.getOriginalFilename();
                if (originalFilename != null && originalFilename.contains(".")) {
                    extension = originalFilename.substring(originalFilename.lastIndexOf("."));
                }
                String nombreUnico = UUID.randomUUID().toString() + extension;
                Path targetPath = uploadPath.resolve(nombreUnico);
                Files.write(targetPath, imagen.getBytes());
                slider.setRutaImagen("/imagenes/slider/" + nombreUnico);
            }
            sliderService.guardar(slider);
            ra.addFlashAttribute("success", "Slide guardado correctamente.");
        } catch (IOException e) {
            ra.addFlashAttribute("error", "Error al guardar la imagen.");
        }
        return "redirect:/configuracion/gestion";
    }

    @PostMapping("/logo/guardar")
    public String guardarLogo(@RequestParam(value = "logo", required = false) MultipartFile logo,
                              @RequestParam(value = "logoCatalogo", required = false) MultipartFile logoCatalogo,
                              @RequestParam(value = "nombreEmpresa", required = false) String nombreEmpresa,
                              @RequestParam(value = "slogan", required = false) String slogan,
                              @RequestParam(value = "telefono", required = false) String telefono,
                              @RequestParam(value = "correo", required = false) String correo,
                              @RequestParam(value = "direccion", required = false) String direccion,
                              @RequestParam(value = "whatsapp", required = false) String whatsapp,
                              @RequestParam(value = "facebook", required = false) String facebook,
                              @RequestParam(value = "instagram", required = false) String instagram,
                              @RequestParam(value = "tiktok", required = false) String tiktok,
                              @RequestParam(value = "youtube", required = false) String youtube,
                              @RequestParam(value = "colorPrimario", required = false) String colorPrimario,
                              @RequestParam(value = "colorSecundario", required = false) String colorSecundario,
                              @RequestParam(defaultValue = "false") boolean paginaPublica,
                              HttpSession session,
                              RedirectAttributes ra) {
        if (!PermissionUtil.puedeEditar(session, OPCION_CONFIG)) {
            ra.addFlashAttribute("error", "No tienes permiso para modificar el logo.");
            return "redirect:/configuracion/gestion";
        }

        try {
            LogoConfig config = logoConfigService.obtenerConfig();
            if (nombreEmpresa != null && !nombreEmpresa.isEmpty()) {
                config.setNombreEmpresa(nombreEmpresa);
            }
            config.setSlogan(slogan);
            config.setTelefono(telefono);
            config.setCorreo(correo);
            config.setDireccion(direccion);
            config.setWhatsapp(whatsapp == null ? null : whatsapp.replaceAll("\\D", ""));
            config.setFacebook(normalizarEnlace(facebook));
            config.setInstagram(normalizarEnlace(instagram));
            config.setTiktok(normalizarEnlace(tiktok));
            config.setYoutube(normalizarEnlace(youtube));
            config.setColorPrimario(normalizarColor(colorPrimario, "#087a42"));
            config.setColorSecundario(normalizarColor(colorSecundario, "#0ea5a3"));
            if (logo != null && !logo.isEmpty()) {
                Path uploadPath = Paths.get(uploadDirLogo).toAbsolutePath().normalize();
                if (!Files.exists(uploadPath)) {
                    Files.createDirectories(uploadPath);
                }
                String extension = "";
                String originalFilename = logo.getOriginalFilename();
                if (originalFilename != null && originalFilename.contains(".")) {
                    extension = originalFilename.substring(originalFilename.lastIndexOf(".")).toLowerCase();
                }

                byte[] nuevoLogo = logo.getBytes();
                Path logoDuplicado = buscarLogoDuplicado(uploadPath, nuevoLogo);
                if (logoDuplicado != null) {
                    config.setRutaLogo("/imagenes/logo/" + logoDuplicado.getFileName().toString());
                } else {
                    String nombreUnico = "logo_" + System.currentTimeMillis() + extension;
                    Path targetPath = uploadPath.resolve(nombreUnico);
                    Files.write(targetPath, nuevoLogo);
                    config.setRutaLogo("/imagenes/logo/" + nombreUnico);
                }
            }
            if (logoCatalogo != null && !logoCatalogo.isEmpty()) {
                config.setRutaLogoCatalogo(guardarImagenLogo(logoCatalogo, "catalogo_"));
            }
            logoConfigService.guardar(config);
            ra.addFlashAttribute("success", "Logo y configuración guardados correctamente.");
        } catch (IOException e) {
            ra.addFlashAttribute("error", "Error al guardar el logo.");
        }
        return paginaPublica ? "redirect:/configuracion/gestion#pagina-publica" : "redirect:/configuracion/gestion";
    }

    private boolean logoExiste(LogoConfig config) {
        if (config == null || config.getRutaLogo() == null || config.getRutaLogo().isBlank()) {
            return false;
        }
        String nombreArchivo = Paths.get(config.getRutaLogo()).getFileName().toString();
        return Files.exists(Paths.get(uploadDirLogo).toAbsolutePath().normalize().resolve(nombreArchivo));
    }

    private Path buscarLogoDuplicado(Path uploadPath, byte[] nuevoLogo) throws IOException {
        if (!Files.exists(uploadPath)) {
            return null;
        }
        try (Stream<Path> archivos = Files.list(uploadPath)) {
            for (Path path : archivos.filter(Files::isRegularFile).toList()) {
                if (Files.size(path) == nuevoLogo.length
                        && java.util.Arrays.equals(Files.readAllBytes(path), nuevoLogo)) {
                    return path;
                }
            }
        }
        return null;
    }

    private String guardarImagenLogo(MultipartFile archivo, String prefijo) throws IOException {
        Path uploadPath = Paths.get(uploadDirLogo).toAbsolutePath().normalize();
        Files.createDirectories(uploadPath);
        String original = archivo.getOriginalFilename();
        String extension = original != null && original.contains(".")
                ? original.substring(original.lastIndexOf(".")).toLowerCase()
                : ".png";
        String nombre = prefijo + System.currentTimeMillis() + extension;
        Files.write(uploadPath.resolve(nombre), archivo.getBytes());
        return "/imagenes/logo/" + nombre;
    }

    private String normalizarEnlace(String enlace) {
        if (enlace == null || enlace.isBlank()) return null;
        String limpio = enlace.trim();
        if ((limpio.startsWith("/") && !limpio.startsWith("//")) || limpio.startsWith("#")) return limpio;
        if (!limpio.matches("(?i)^https?://.+")) return "https://" + limpio;
        return limpio;
    }

    private String normalizarColor(String color, String fallback) {
        return color != null && color.matches("^#[0-9a-fA-F]{6}$") ? color : fallback;
    }

    @PostMapping("/slider/eliminar/{id}")
    public String eliminarSlider(@PathVariable Long id, HttpSession session, RedirectAttributes ra) {
        if (!PermissionUtil.puedeEliminar(session, OPCION_CONFIG)) {
            ra.addFlashAttribute("error", "No tienes permiso para eliminar slides.");
            return "redirect:/configuracion/gestion";
        }
        sliderService.eliminar(id);
        ra.addFlashAttribute("success", "Slide eliminado correctamente.");
        return "redirect:/configuracion/gestion";
    }

    @PostMapping("/slider/cambiar-estado/{id}")
    public String cambiarEstadoSlider(@PathVariable Long id, HttpSession session, RedirectAttributes ra) {
        if (!PermissionUtil.puedeEditar(session, OPCION_CONFIG)) {
            ra.addFlashAttribute("error", "No tienes permiso para cambiar el estado.");
            return "redirect:/configuracion/gestion";
        }
        Slider slider = sliderService.buscarPorId(id);
        if (slider != null) {
            slider.setActivo(!slider.getActivo());
            sliderService.guardar(slider);
        }
        return "redirect:/configuracion/gestion";
    }
}
