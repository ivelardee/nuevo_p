package com.example.acceso.controller;

import com.example.acceso.service.*;
import com.example.acceso.util.PermissionUtil;
import jakarta.servlet.http.HttpSession;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.*;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.server.ResponseStatusException;
import java.io.IOException;

@Controller
public class InicioController {
    private final ContenidoInicioService contenido;
    private final LogoConfigService marca;
    private final SliderService slides;
    public InicioController(ContenidoInicioService contenido, LogoConfigService marca, SliderService slides) { this.contenido = contenido; this.marca = marca; this.slides = slides; }
    @GetMapping("/inicio")
    public String inicio(Model model, HttpSession session) throws IOException {
        model.addAttribute("logoConfig", marca.obtenerConfig());
        model.addAttribute("sliders", slides.listarActivos());
        var portada = contenido.leer();
        model.addAttribute("contenido", portada);
        model.addAttribute("textosInicio", portada.textos());
        model.addAttribute("gestionar", autorizado(session));
        return "inicio";
    }
    private boolean autorizado(HttpSession session) {
        return session.getAttribute("usuarioLogeado") != null && PermissionUtil.puedeEditar(session, "Gestión Slider y Logo");
    }
    @ExceptionHandler(ResponseStatusException.class)
    @ResponseBody
    public ResponseEntity<String> accesoDenegado(ResponseStatusException error) {
        return ResponseEntity.status(error.getStatusCode()).body("No tienes permiso para administrar este contenido.");
    }
    @ExceptionHandler(org.springframework.web.multipart.MaxUploadSizeExceededException.class)
    public String archivoGrande(RedirectAttributes flash) {
        flash.addFlashAttribute("error", "El video supera el límite permitido de 30 MB.");
        return "redirect:/configuracion/gestion#pagina-publica";
    }
    @GetMapping("/configuracion/inicio")
    public String gestion(Model model, HttpSession session) throws IOException {
        if (!autorizado(session)) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        return "redirect:/configuracion/gestion#pagina-publica";
    }
    @PostMapping("/configuracion/inicio/{accion}")
    public String guardar(@PathVariable String accion, @RequestParam String token,
        @RequestParam(defaultValue="") String empresa, @RequestParam(defaultValue="") String titulo,
        @RequestParam(defaultValue="") String descripcion, @RequestParam(defaultValue="") String id,
        @RequestParam(required=false) MultipartFile video, HttpSession session, RedirectAttributes flash) {
        if (!autorizado(session) || !token.equals(session.getAttribute("inicioToken"))) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        try {
            switch (accion) {
                case "empresa" -> contenido.empresa(empresa);
                case "video" -> { if (video == null) throw new IllegalArgumentException("Selecciona un video."); contenido.subir(titulo, descripcion, video); }
                case "eliminar" -> contenido.eliminar(id);
                case "editar-video" -> contenido.editarVideo(id, titulo, descripcion);
                default -> throw new IllegalArgumentException("Acción no disponible.");
            }
            flash.addFlashAttribute("success", "Contenido actualizado correctamente.");
        } catch (IllegalArgumentException e) { flash.addFlashAttribute("error", e.getMessage()); }
        catch (IOException e) { flash.addFlashAttribute("error", "No se pudo guardar el contenido. Revisa el espacio y los permisos del servidor."); }
        return "redirect:/configuracion/gestion#pagina-publica";
    }
    @PostMapping("/configuracion/inicio/textos")
    public String guardarTextos(@RequestParam String token, @RequestParam java.util.Map<String, String> datos,
                               HttpSession session, RedirectAttributes flash) {
        if (!autorizado(session) || !token.equals(session.getAttribute("inicioToken"))) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        java.util.Map<String, String> cambios = new java.util.LinkedHashMap<>();
        datos.forEach((clave, valor) -> { if (clave.startsWith("texto.")) cambios.put(clave.substring(6), valor); });
        try {
            contenido.textos(cambios);
            flash.addFlashAttribute("success", "Textos de la página pública actualizados correctamente.");
        } catch (IllegalArgumentException error) { flash.addFlashAttribute("error", error.getMessage()); }
        catch (IOException error) { flash.addFlashAttribute("error", "No se pudieron guardar los textos. Intenta nuevamente."); }
        return "redirect:/configuracion/gestion#pagina-publica";
    }

    @GetMapping("/media/inicio/{nombre}")
    @ResponseBody
    public ResponseEntity<FileSystemResource> video(@PathVariable String nombre) throws IOException {
        var archivo = contenido.archivo(nombre);
        if (archivo == null) return ResponseEntity.notFound().build();
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(nombre.endsWith(".mp4") ? "video/mp4" : "video/webm"))
            .header("X-Content-Type-Options", "nosniff").body(new FileSystemResource(archivo));
    }
}
