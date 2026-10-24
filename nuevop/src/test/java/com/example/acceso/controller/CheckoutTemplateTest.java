package com.example.acceso.controller;

import com.example.acceso.model.LogoConfig;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.*;
import org.thymeleaf.context.WebContext;
import org.thymeleaf.spring6.SpringTemplateEngine;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;
import org.thymeleaf.web.servlet.JakartaServletWebApplication;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class CheckoutTemplateTest {
    @Test void renderizaCheckoutYPasarela() throws Exception {
        var resolver=new ClassLoaderTemplateResolver();
        resolver.setPrefix("templates/");resolver.setSuffix(".html");resolver.setCharacterEncoding("UTF-8");
        var engine=new SpringTemplateEngine();engine.setTemplateResolver(resolver);
        var servlet=new MockServletContext();
        var request=new MockHttpServletRequest(servlet);request.setRequestURI("/checkout");
        var exchange=JakartaServletWebApplication.buildApplication(servlet).buildExchange(request,new MockHttpServletResponse());
        Map<String,Object> model=new HashMap<>();
        model.put("logoConfig",new LogoConfig());model.put("mercadopagoDisponible",true);
        model.put("carritoCantidad",1);model.put("total",35.5);model.put("envio",0.0);
        model.put("carrito",List.of(Map.of("nombre","Producto","imagen","/producto.png","cantidad",1,"precio",35.5,"subtotal",35.5)));
        var context=new WebContext(exchange,Locale.forLanguageTag("es-PE"),model);
        String html=engine.process("checkout",context);
        assertTrue(html.contains("Continuar a Mercado Pago"));
        String pasarela=engine.process("pago-mercadopago",context);
        assertTrue(pasarela.contains("id=\"deliveryForm\""));
        assertTrue(pasarela.contains("Producto"));
        assertTrue(pasarela.contains("class=\"summary-product\""));
        java.nio.file.Files.createDirectories(java.nio.file.Path.of("target/ui-review"));
        java.nio.file.Files.writeString(java.nio.file.Path.of("target/ui-review/pago-entrega.html"),pasarela);
        model.put("pedidoId",10L);model.put("mpCsrf","token");
        String pago=engine.process("pago-mercadopago",new WebContext(exchange,Locale.ROOT,model));
        assertTrue(pago.contains("cardPaymentBrick_container"));
        assertTrue(pago.contains("class=\"summary-product\""));
        java.nio.file.Files.writeString(java.nio.file.Path.of("target/ui-review/pago-metodos.html"),pago);
    }
}
