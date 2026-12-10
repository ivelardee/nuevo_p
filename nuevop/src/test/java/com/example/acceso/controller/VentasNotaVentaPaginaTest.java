package com.example.acceso.controller;

import com.example.acceso.model.Perfil;
import com.example.acceso.model.Usuario;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import java.nio.charset.StandardCharsets;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties={"spring.jpa.hibernate.ddl-auto=none","app.mercadopago.enabled=false"})
@AutoConfigureMockMvc
class VentasNotaVentaPaginaTest {
    @Autowired MockMvc mvc;
    @Test void productosMuestraOfertaYEtiquetasSinDuplicarCodigoEnFormulario() throws Exception {
        Usuario usuario=new Usuario();usuario.setNombre("Revisión");Perfil perfil=new Perfil();perfil.setNombre("administrador");perfil.setEsSuperAdmin(true);usuario.setPerfil(perfil);
        MockHttpSession session=new MockHttpSession();session.setAttribute("usuarioLogeado",usuario);
        var result=mvc.perform(get("/productos/listar").session(session)).andExpect(status().isOk()).andReturn();
        assertNull(result.getResolvedException());String html=result.getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertTrue(html.contains("Costo unitario de referencia"));assertTrue(html.contains("Oferta por cantidad"));
        assertEquals(1,html.split("name=\"codigoBarras\"",-1).length-1);
        assertTrue(html.contains("/etiqueta"));
    }
    @Test void pantallasOfrecenSoloNotasDeVenta() throws Exception {
        Usuario usuario=new Usuario();usuario.setNombre("Revisión");
        Perfil perfil=new Perfil();perfil.setNombre("administrador");perfil.setEsSuperAdmin(true);usuario.setPerfil(perfil);
        MockHttpSession session=new MockHttpSession();session.setAttribute("usuarioLogeado",usuario);
        for(String url:new String[]{"/ventas/listar","/ventas/nueva","/ventas/pago"}) {
            var result=mvc.perform(get(url).session(session)).andExpect(status().isOk()).andReturn();
            assertNull(result.getResolvedException());
            String html=result.getResponse().getContentAsString(StandardCharsets.UTF_8);
            assertFalse(html.contains("modalNotaCredito"));assertFalse(html.contains("Emitir nota de crédito"));
            assertTrue(html.contains("Nota de venta"));
        }
        mvc.perform(get("/ventas/api/series-comprobante").session(session)).andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].nombre").value("Nota de Venta"));
    }
}
