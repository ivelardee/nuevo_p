package com.example.acceso.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

@ExtendWith(OutputCaptureExtension.class)
class CodigoCelularServiceTest {
    private final CodigoCelularService service = new CodigoCelularService("sms.example.invalid", "clave-de-prueba", "NaturalTime");
    private final MockRestServiceServer server = MockRestServiceServer.bindTo(
            (RestTemplate) ReflectionTestUtils.getField(service, "restTemplate")).build();
    @Test void sinConfiguracionRechazaSinRegistrarCodigo(CapturedOutput output) {
        assertThrows(IllegalStateException.class, () -> new CodigoCelularService("", "", "NaturalTime").enviarCodigo("999888777", "183947"));
        assertFalse(output.getAll().contains("183947"));
    }
    @Test void proveedorAceptaYNoExponeElCodigo(CapturedOutput output) {
        server.expect(requestTo("https://sms.example.invalid/sms/2/text/advanced"))
            .andExpect(jsonPath("$.messages[0].destinations[0].to").value("51999888777"))
            .andRespond(withSuccess("{\"messages\":[{\"messageId\":\"id-prueba\",\"status\":{\"groupId\":1}}]}", MediaType.APPLICATION_JSON));
        assertDoesNotThrow(() -> service.enviarCodigo("999888777", "183947"));
        server.verify();
        assertFalse(output.getAll().contains("183947"));
    }
    @Test void respuestaHttpExitosaConRechazoNoEsEnvioExitoso() {
        server.expect(anything()).andRespond(withSuccess("{\"messages\":[{\"messageId\":\"id-prueba\",\"status\":{\"groupId\":5}}]}", MediaType.APPLICATION_JSON));
        assertThrows(IllegalStateException.class, () -> service.enviarCodigo("999888777", "183947"));
        server.verify();
    }
    @Test void respuestaVaciaNoEsEnvioExitoso() {
        server.expect(anything()).andRespond(withSuccess("{}", MediaType.APPLICATION_JSON));
        assertThrows(IllegalStateException.class, () -> service.enviarCodigo("999888777", "183947"));
    }
    @Test void errorDelProveedorNoFiltraRespuestaPrivada(CapturedOutput output) {
        server.expect(anything()).andRespond(withStatus(HttpStatus.UNAUTHORIZED).body("secreto-proveedor-183947"));
        var error = assertThrows(IllegalStateException.class, () -> service.enviarCodigo("999888777", "183947"));
        assertFalse(output.getAll().contains("183947"));
        assertFalse(error.toString().contains("183947"));
    }
}
