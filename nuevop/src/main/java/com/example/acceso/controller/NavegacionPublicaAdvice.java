package com.example.acceso.controller;

import com.example.acceso.service.ContenidoInicioService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;
import java.io.IOException;
import java.util.Map;

/** Mantiene los nombres del menú y del pie compartidos con la portada. */
@ControllerAdvice(assignableTypes = CatalogoController.class)
public class NavegacionPublicaAdvice {
    private final ContenidoInicioService contenido;

    public NavegacionPublicaAdvice(ContenidoInicioService contenido) {
        this.contenido = contenido;
    }

    @ModelAttribute("textosInicio")
    public Map<String, String> textosInicio(HttpServletRequest request) throws IOException {
        return (request.getContextPath() + "/catalogo").equals(request.getRequestURI()) ? contenido.leer().textos() : null;
    }
}
