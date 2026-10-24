package com.example.acceso.controller;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.TypeMismatchException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

import java.util.Map;

@ControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger logger = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(TypeMismatchException.class)
    public Object handleTypeMismatchException(TypeMismatchException ex, HttpServletRequest request) {
        logger.warn("Se detecto un intento de acceder a una URL con un tipo de dato incorrecto. "
                + "Valor: '{}', Tipo requerido: '{}'. Redirigiendo a la pagina de inicio.",
                ex.getValue(), ex.getRequiredType());
        if (esperaJson(request)) {
            return jsonError(HttpStatus.BAD_REQUEST, "Dato invalido en la solicitud.");
        }
        return "redirect:/";
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public Object handleDataIntegrityViolation(DataIntegrityViolationException ex, Model model, HttpServletRequest request) {
        logger.error("Error de integridad de datos", ex);

        String mensaje = "Error al procesar la solicitud.";
        String errorDb = ex.getMessage();

        if (errorDb != null) {
            if (errorDb.contains("Duplicate entry")) {
                if (errorDb.contains("usuario") || errorDb.contains("username")) {
                    mensaje = "El nombre de usuario ya existe. Por favor, elige otro.";
                } else if (errorDb.contains("correo") || errorDb.contains("email")) {
                    mensaje = "El correo electronico ya esta registrado.";
                } else if (errorDb.contains("documento")) {
                    mensaje = "El documento ya existe en el sistema.";
                } else {
                    mensaje = "Este registro ya existe en el sistema.";
                }
            } else if (errorDb.contains("cannot be null")) {
                mensaje = "Por favor, completa todos los campos requeridos.";
            } else if (errorDb.contains("foreign key")) {
                mensaje = "No se puede eliminar este registro porque tiene dependencias.";
            }
        }

        if (esperaJson(request)) {
            return jsonError(HttpStatus.BAD_REQUEST, mensaje);
        }
        model.addAttribute("error", mensaje);
        return "error";
    }

    @ExceptionHandler(Exception.class)
    public Object handleGeneralException(Exception ex, Model model, HttpServletRequest request) {
        logger.error("Error no controlado en la aplicacion", ex);
        if (esperaJson(request)) {
            return jsonError(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Ocurrio un error inesperado al procesar el pedido. Detalle tecnico: " + ex.getClass().getSimpleName());
        }
        model.addAttribute("error", "Ocurrio un error inesperado. Por favor, intenta de nuevo.");
        return "error";
    }

    private boolean esperaJson(HttpServletRequest request) {
        String uri = request.getRequestURI();
        String accept = request.getHeader("Accept");
        String requestedWith = request.getHeader("X-Requested-With");
        return "/catalogo/pedido".equals(uri)
                || (accept != null && accept.contains("application/json"))
                || "XMLHttpRequest".equalsIgnoreCase(requestedWith);
    }

    private ResponseEntity<Map<String, Object>> jsonError(HttpStatus status, String mensaje) {
        return ResponseEntity.status(status).body(Map.of(
                "status", "error",
                "message", mensaje
        ));
    }
}
