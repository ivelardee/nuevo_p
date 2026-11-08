package com.example.acceso.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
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

    @ExceptionHandler(org.springframework.web.server.ResponseStatusException.class)
    public Object estado(org.springframework.web.server.ResponseStatusException ex, HttpServletRequest request, HttpServletResponse response, Model model) {
        return responder(ex.getStatusCode().value(), ex.getReason() == null ? "No se pudo completar la solicitud." : ex.getReason(), request, response, model);
    }

    @ExceptionHandler({IllegalArgumentException.class, org.springframework.http.converter.HttpMessageNotReadableException.class,
        org.springframework.web.bind.MissingServletRequestParameterException.class, jakarta.validation.ConstraintViolationException.class})
    public Object datosInvalidos(Exception ex, HttpServletRequest request, HttpServletResponse response, Model model) {
        String mensaje = ex instanceof IllegalArgumentException && ex.getMessage() != null
            ? ex.getMessage() : "Revisa los campos obligatorios y el formato de los datos.";
        return responder(400, mensaje, request, response, model);
    }

    @ExceptionHandler(org.springframework.web.bind.MethodArgumentNotValidException.class)
    public Object validacion(org.springframework.web.bind.MethodArgumentNotValidException ex, HttpServletRequest request, HttpServletResponse response, Model model) {
        String mensaje = ex.getBindingResult().getFieldErrors().stream().map(e -> e.getField() + ": " + e.getDefaultMessage())
            .distinct().limit(5).collect(java.util.stream.Collectors.joining(". "));
        return responder(400, mensaje.isBlank() ? "Revisa los datos ingresados." : mensaje, request, response, model);
    }

    private Object responder(int status, String mensaje, HttpServletRequest request, HttpServletResponse response, Model model) {
        if (esperaJson(request)) return ResponseEntity.status(status).body(Map.of("status", "error", "message", mensaje));
        response.setStatus(status);
        model.addAttribute("error", mensaje);
        return "error";
    }

    private static final Logger logger = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(TypeMismatchException.class)
    public Object handleTypeMismatchException(TypeMismatchException ex, HttpServletRequest request, HttpServletResponse response, Model model) {
        logger.warn("Se detecto un intento de acceder a una URL con un tipo de dato incorrecto. "
                + "Valor: '{}', Tipo requerido: '{}'. Redirigiendo a la pagina de inicio.",
                ex.getValue(), ex.getRequiredType());
        if (esperaJson(request)) {
            return jsonError(HttpStatus.BAD_REQUEST, "Dato invalido en la solicitud.");
        }
        return responder(400, "Dato inválido en la solicitud.", request, response, model);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public Object handleDataIntegrityViolation(DataIntegrityViolationException ex, Model model, HttpServletRequest request, HttpServletResponse response) {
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
        return responder(400, mensaje, request, response, model);
    }

    @ExceptionHandler(Exception.class)
    public Object handleGeneralException(Exception ex, Model model, HttpServletRequest request, HttpServletResponse response) {
        logger.error("Error no controlado en la aplicacion", ex);
        return responder(500, "No se pudo completar la operación. Intenta nuevamente; si continúa, contacta al administrador.", request, response, model);
    }

    private boolean esperaJson(HttpServletRequest request) {
        String uri = request.getRequestURI();
        String accept = request.getHeader("Accept");
        String requestedWith = request.getHeader("X-Requested-With");
        return "/catalogo/pedido".equals(uri)
                || uri.contains("/api/")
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
