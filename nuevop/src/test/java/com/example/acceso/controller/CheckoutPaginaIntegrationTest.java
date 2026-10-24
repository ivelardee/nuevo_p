package com.example.acceso.controller;

import com.example.acceso.model.*;
import com.example.acceso.service.ProductoService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import java.util.LinkedHashMap;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

@SpringBootTest(properties={"spring.jpa.hibernate.ddl-auto=none","app.mercadopago.enabled=false"})
@AutoConfigureMockMvc
class CheckoutPaginaIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired ProductoService productos;

    @Test void finalizarCompraAbrePasarelaConCarritoReal() throws Exception {
        Producto producto=productos.listarActivos().stream().findFirst().orElseThrow();
        Usuario usuario=new Usuario();usuario.setCliente(new Cliente());
        MockHttpSession session=new MockHttpSession();session.setAttribute("usuarioLogeado",usuario);
        var carrito=new LinkedHashMap<Long,Integer>();carrito.put(producto.getId(),1);
        session.setAttribute("catalogoCarrito",carrito);
        var result=mvc.perform(get("/checkout").session(session)).andReturn();
        assertNull(result.getResolvedException(),()->String.valueOf(result.getResolvedException()));
        assertEquals("pago-mercadopago",result.getModelAndView().getViewName());
        assertTrue(result.getResponse().getContentAsString().contains("MERCADO PAGO"));
    }
}
