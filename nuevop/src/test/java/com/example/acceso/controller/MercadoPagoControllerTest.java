package com.example.acceso.controller;

import com.example.acceso.model.Usuario;
import com.example.acceso.service.MercadoPagoService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import java.util.Map;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class MercadoPagoControllerTest {
    MercadoPagoService pagos;
    MockMvc mvc;
    MockHttpSession session;
    Usuario usuario;

    @BeforeEach void preparar() {
        pagos=mock(MercadoPagoService.class);
        mvc=MockMvcBuilders.standaloneSetup(new MercadoPagoController(pagos)).build();
        session=new MockHttpSession(); usuario=new Usuario();
        session.setAttribute("usuarioLogeado",usuario); session.setAttribute("mpCsrf","seguro");
    }

    @Test void exigeTokenParaModificarPago() throws Exception {
        mvc.perform(post("/mis-pedidos/10/mercadopago/iniciar").session(session))
            .andExpect(status().isForbidden());
        mvc.perform(post("/mis-pedidos/10/mercadopago/iniciar").session(session).header("X-MP-CSRF","otro"))
            .andExpect(status().isForbidden());
        verifyNoInteractions(pagos);
    }

    @Test void iniciaSoloConLaSesionYTokenCorrectos() throws Exception {
        when(pagos.iniciar(10L,usuario,false)).thenReturn(Map.of("estado","CREADO"));
        mvc.perform(post("/mis-pedidos/10/mercadopago/iniciar").session(session).header("X-MP-CSRF","seguro"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.estado").value("CREADO"));
        verify(pagos).iniciar(10L,usuario,false);
    }
}
