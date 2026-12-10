package com.example.acceso.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import java.util.List;
import java.util.Map;

@Service
public class CodigoCelularService {
    private static final Logger logger = LoggerFactory.getLogger(CodigoCelularService.class);

    private final RestTemplate restTemplate;
    private final String infobipBaseUrl;
    private final String infobipApiKey;
    private final String smsRemitente;

    public CodigoCelularService(@Value("${app.sms.infobip.base-url:}") String infobipBaseUrl,
                                @Value("${app.sms.infobip.api-key:}") String infobipApiKey,
                                @Value("${app.sms.remitente:NaturalTime}") String smsRemitente) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(8000);
        requestFactory.setReadTimeout(12000);
        this.restTemplate = new RestTemplate(requestFactory);
        this.infobipBaseUrl = infobipBaseUrl;
        this.infobipApiKey = infobipApiKey;
        this.smsRemitente = smsRemitente;
    }

    public void enviarCodigo(String celular, String codigo) {
        if (celular == null || celular.isBlank()) {
            throw new IllegalArgumentException("El usuario no tiene celular registrado.");
        }
        if (infobipApiKey == null || infobipApiKey.isBlank() || infobipBaseUrl == null || infobipBaseUrl.isBlank()) {
            throw new IllegalStateException("El envio de SMS no esta configurado. Usa el correo o contacta al administrador.");
        }

        String numero = normalizarCelularPeru(celular);
        String url = "https://" + infobipBaseUrl.replaceFirst("^https?://", "").replaceAll("/+$", "") + "/sms/2/text/advanced";
        String mensaje = "Tu codigo de verificacion Natural Time es: " + codigo;

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setAccept(List.of(MediaType.APPLICATION_JSON));
        headers.set(HttpHeaders.AUTHORIZATION, "App " + infobipApiKey);

        Map<String, Object> body = Map.of(
                "messages", List.of(Map.of(
                        "from", smsRemitente,
                        "destinations", List.of(Map.of("to", numero)),
                        "text", mensaje
                ))
        );

        try {
            var response = restTemplate.postForEntity(url, new HttpEntity<>(body, headers), String.class);
            var messages = new ObjectMapper().readTree(response.getBody() == null ? "{}" : response.getBody()).path("messages");
            if (!messages.isArray() || messages.size() != 1) {
                throw new IllegalStateException("El proveedor no confirmo la aceptacion del SMS. Intenta nuevamente o usa el correo.");
            }
            var message = messages.get(0);
            int group = message.path("status").path("groupId").asInt(-1);
            if ((group != 1 && group != 3) || message.path("messageId").asText("").isBlank()) {
                throw new IllegalStateException("El proveedor rechazo el SMS. Usa el correo o contacta al administrador.");
            }
            logger.info("Solicitud de SMS aceptada para {}", enmascararCelular(numero));
        } catch (RestClientException | JsonProcessingException e) {
            // La respuesta del proveedor puede contener datos privados: no registrarla.
            logger.warn("Fallo al solicitar SMS para {} ({})", enmascararCelular(numero), e.getClass().getSimpleName());
            throw new IllegalStateException("No se pudo confirmar el envio por SMS. Usa el correo o contacta al administrador.");
        }
    }

    private String normalizarCelularPeru(String celular) {
        String numero = celular.replaceAll("\\D", "");
        if (!numero.matches("9\\d{8}") && !numero.matches("51(9\\d{8})")) {
            throw new IllegalArgumentException("El celular registrado no es valido. Usa 9 digitos o 51 + 9 digitos.");
        }
        return numero.startsWith("51") ? numero : "51" + numero;
    }

    private String enmascararCelular(String celular) {
        String numero = celular.replaceAll("\\D", "");
        if (numero.length() < 4) {
            return "****";
        }
        return "*****" + numero.substring(numero.length() - 4);
    }
}
