package com.example.acceso.controller;

import com.example.acceso.model.EventoAuditoria;
import com.example.acceso.model.Usuario;
import com.example.acceso.repository.EventoAuditoriaRepository;
import com.example.acceso.util.PermissionUtil;
import jakarta.servlet.http.HttpSession;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.time.LocalDate;

@Controller
@RequestMapping("/usuarios/actividades")
public class ActividadController {
    private final EventoAuditoriaRepository eventos;
    public ActividadController(EventoAuditoriaRepository eventos) { this.eventos = eventos; }

    @GetMapping
    public String listar(@RequestParam(defaultValue="") String usuario,
                         @RequestParam(defaultValue="") String accion,
                         @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate desde,
                         @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate hasta,
                         @RequestParam(defaultValue="0") int pagina, HttpSession session, Model model) {
        if (!(session.getAttribute("usuarioLogeado") instanceof Usuario actual))
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        if (actual.getCliente() != null || !PermissionUtil.puedeVer(session, "Gestión de Usuarios"))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        if (desde != null && hasta != null && desde.isAfter(hasta)) {
            model.addAttribute("errorFiltro", "La fecha inicial no puede ser posterior a la fecha final.");
            model.addAttribute("eventos", Page.empty());
        } else {
            // El historial muestra actividades; los registros tecnicos antiguos se conservan en la base.
            Specification<EventoAuditoria> filtro = (r, q, cb) -> cb.and(
                    cb.notLike(r.get("accion"), "Solicitud HTTP:%"),
                    cb.notLike(r.get("accion"), "SOLICITUD\\_%", '\\'));
            if (!usuario.isBlank()) filtro = filtro.and((r, q, cb) -> cb.equal(cb.lower(r.get("usuario")), usuario.trim().toLowerCase(java.util.Locale.ROOT)));
            if (!accion.isBlank()) filtro = filtro.and((r, q, cb) -> cb.equal(cb.upper(r.get("accion")), accion.trim().toUpperCase(java.util.Locale.ROOT)));
            if (desde != null) filtro = filtro.and((r, q, cb) -> cb.greaterThanOrEqualTo(r.get("fecha"), desde.atStartOfDay()));
            if (hasta != null) filtro = filtro.and((r, q, cb) -> cb.lessThan(r.get("fecha"), hasta.plusDays(1).atStartOfDay()));
            model.addAttribute("eventos", eventos.findAll(filtro, PageRequest.of(Math.max(0, pagina), 25, Sort.by(Sort.Direction.DESC, "fecha", "id"))));
        }
        model.addAttribute("usuario", usuario);
        model.addAttribute("accion", accion);
        model.addAttribute("desde", desde);
        model.addAttribute("hasta", hasta);
        return "actividades";
    }
}
