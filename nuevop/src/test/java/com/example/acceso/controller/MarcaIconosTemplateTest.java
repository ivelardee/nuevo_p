package com.example.acceso.controller;

import com.example.acceso.model.LogoConfig;
import org.junit.jupiter.api.Test;
import org.thymeleaf.context.Context;
import org.thymeleaf.spring6.SpringTemplateEngine;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;

class MarcaIconosTemplateTest {
    private SpringTemplateEngine engine() {
        var resolver = new ClassLoaderTemplateResolver();
        resolver.setPrefix("templates/");resolver.setSuffix(".html");
        var engine = new SpringTemplateEngine();engine.setTemplateResolver(resolver);
        return engine;
    }
    @Test void usaSiempreLogoPrincipalYActualizaElEnlaceAlCambiarlo() {
        var engine = engine();var context = new Context();var logo = new LogoConfig();
        logo.setRutaLogo("/imagenes/logo/principal.png");
        logo.setRutaLogoCatalogo("/imagenes/logo/anterior.png");
        context.setVariable("logoConfig", logo);context.setVariable("logoDisponible", true);
        String html = engine.process("marca-fragmentos", Set.of("iconos"), context);
        assertTrue(html.contains("rel=\"icon\""));assertTrue(html.contains("/imagenes/logo/principal.png"));
        assertTrue(html.contains("rel=\"apple-touch-icon\""));assertFalse(html.contains("anterior.png"));
        logo.setRutaLogo("/imagenes/logo/nuevo.png");
        html = engine.process("marca-fragmentos", Set.of("iconos"), context);
        assertTrue(html.contains("/imagenes/logo/nuevo.png"));assertFalse(html.contains("principal.png"));
    }
    @Test void usaImagenDeReservaSiElLogoPrincipalNoEstaDisponible() {
        var context = new Context();context.setVariable("logoDisponible", false);
        String html = engine().process("marca-fragmentos", Set.of("iconos"), context);
        assertTrue(html.contains("/imagenes/marca-original.png"));
    }
}
