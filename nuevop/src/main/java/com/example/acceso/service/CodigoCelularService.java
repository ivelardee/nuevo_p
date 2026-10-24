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

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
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
            logger.warn("SMS Infobip no configurado. Codigo de doble verificacion para celular {}: {}",
                    enmascararCelular(celular), codigo);
            return;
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
            restTemplate.postForEntity(url, new HttpEntity<>(body, headers), String.class);
            logger.info("Codigo de doble verificacion enviado por SMS a {}", enmascararCelular(numero));
        } catch (RestClientException e) {
            logger.error("No se pudo enviar el codigo SMS a {}", enmascararCelular(numero), e);
            throw new IllegalStateException("No se pudo enviar el codigo por SMS. Verifica la clave API y el numero registrado.");
        }
    }

    public String crearWhatsappUrl(String celular, String codigo) {
        if (celular == null || celular.isBlank()) {
            throw new IllegalArgumentException("El usuario no tiene celular registrado.");
        }
        String numero = normalizarCelularPeru(celular);
        String mensaje = "Mi codigo de verificacion Natural Time es: " + codigo;
        logger.info("Codigo de doble verificacion por WhatsApp para {}: {}", enmascararCelular(numero), codigo);
        return "https://wa.me/" + numero + "?text=" + URLEncoder.encode(mensaje, StandardCharsets.UTF_8);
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
