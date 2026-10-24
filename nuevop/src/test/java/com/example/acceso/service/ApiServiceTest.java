package com.example.acceso.service;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class ApiServiceTest {
    @Test
    void sinTokenNoHaceSolicitudes() {
        ApiService service = new ApiService();
        var server = servidor(service);
        assertEquals(true, service.consultarDocumento("12345678").get("error"));
        server.verify();
    }

    @Test
    void usaTokenConfiguradoYConservaNormalizacion() {
        for (String token : new String[]{"token-de-prueba", "Bearer token-de-prueba"}) {
            ApiService service = new ApiService();
            ReflectionTestUtils.setField(service, "token", token);
            var server = servidor(service);
            server.expect(requestTo("https://app.apiinti.dev/api/v1/dni/12345678"))
                    .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer token-de-prueba"))
                    .andRespond(withSuccess("{\"data\":{\"nombres\":\"Persona\",\"apellidos\":\"Prueba\"}}", MediaType.APPLICATION_JSON));
            assertEquals("Persona Prueba", service.consultarDocumento("12345678").get("nombreCompleto"));
            server.verify();
        }
    }

    @Test
    void noDevuelveDetallesPrivadosDelProveedor() {
        ApiService service = new ApiService();
        ReflectionTestUtils.setField(service, "token", "token-de-prueba");
        var server = servidor(service);
        server.expect(requestTo("https://app.apiinti.dev/api/v1/dni/12345678"))
                .andRespond(withStatus(HttpStatus.UNAUTHORIZED).body("detalle-privado-del-proveedor"));
        var respuesta = service.consultarDocumento("12345678");
        assertEquals(true, respuesta.get("error"));
        assertFalse(respuesta.toString().contains("detalle-privado"));
        assertFalse(respuesta.toString().contains("token-de-prueba"));
        server.verify();
    }

    private MockRestServiceServer servidor(ApiService service) {
        return MockRestServiceServer.bindTo((RestTemplate) ReflectionTestUtils.getField(service, "restTemplate")).build();
    }
}
