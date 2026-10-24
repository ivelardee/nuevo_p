package com.example.acceso.controller;

import com.example.acceso.service.CobranzaService;
import com.example.acceso.util.PermissionUtil;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

// Cobranza deshabilitada: el negocio opera exclusivamente al contado.
@RequestMapping("/cobranza")
public class CobranzaController {
    private final CobranzaService cobranzaService;

    public CobranzaController(CobranzaService cobranzaService) {
        this.cobranzaService = cobranzaService;
    }

    @PostMapping("/cuotas/{id}/correo")
    public ResponseEntity<Map<String, Object>> enviarCorreo(@PathVariable Long id, HttpSession session) {
        if (session.getAttribute("usuarioLogeado") == null)
            return ResponseEntity.status(401).body(Map.of("success", false, "message", "La sesion ha expirado."));
        if (!PermissionUtil.puedeEditar(session, "Historial de Ventas"))
            return ResponseEntity.status(403).body(Map.of("success", false, "message", "No tienes permiso para gestionar cobranzas."));
        try {
            cobranzaService.enviarCorreoCobranza(id);
            return ResponseEntity.ok(Map.of("success", true, "message", "Recordatorio enviado por correo."));
        } catch (Exception e) {
            String mensaje = e.getMessage() == null || e.getMessage().isBlank() ? "No fue posible enviar el correo." : e.getMessage();
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", mensaje));
        }
    }

    @PostMapping("/cuotas/{id}/contacto")
    public ResponseEntity<Map<String, Object>> registrarContacto(@PathVariable Long id,
                                                                  @RequestBody(required = false) Map<String, String> datos,
                                                                  HttpSession session) {
        if (session.getAttribute("usuarioLogeado") == null)
            return ResponseEntity.status(401).body(Map.of("success", false, "message", "La sesion ha expirado."));
        if (!PermissionUtil.puedeEditar(session, "Historial de Ventas"))
            return ResponseEntity.status(403).body(Map.of("success", false, "message", "No tienes permiso para gestionar cobranzas."));
        try {
            if (datos == null) throw new IllegalArgumentException("Debes ingresar los datos de contacto.");
            CobranzaService.AlertaCobranza alerta =
                    cobranzaService.registrarContacto(id, datos.get("canal"), datos.get("valor"));
            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "message", "Contacto guardado correctamente.",
                    "whatsappUrl", alerta.getWhatsappUrl() != null ? alerta.getWhatsappUrl() : ""
            ));
        } catch (Exception e) {
            String mensaje = e.getMessage() == null || e.getMessage().isBlank() ? "No fue posible guardar el contacto." : e.getMessage();
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", mensaje));
        }
    }
}
