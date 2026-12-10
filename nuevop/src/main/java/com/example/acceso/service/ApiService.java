package com.example.acceso.service;

import org.springframework.http.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import java.util.HashMap;
import java.util.Map;

@Service
public class ApiService {

    @Value("${app.apiinti.token:}")
    private String token;
    private final RestTemplate restTemplate = crearClienteHttp();

    private static RestTemplate crearClienteHttp() {
        var factory = new org.springframework.http.client.SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(5000);
        factory.setReadTimeout(10000);
        return new RestTemplate(factory);
    }
    private final String BASE_URL = "https://app.apiinti.dev/api/v1/";

    public Map<String, Object> consultarDocumento(String documento) {
        if (documento == null || !documento.matches("[0-9]{8}|[0-9]{11}")) {
            return Map.of("error", true, "mensaje", "Ingresa un DNI de 8 digitos o RUC de 11 digitos.");
        }
        String endpoint = (documento.length() == 8) ? "dni/" : "ruc/";
        String url = BASE_URL + endpoint + documento;


        HttpHeaders headers = new HttpHeaders();
        if (token == null || token.isBlank()) {
            return Map.of("error", true, "mensaje", "La consulta de documentos no está configurada.");
        }
        String authorization = token.trim();
        if (!authorization.regionMatches(true, 0, "Bearer ", 0, 7)) {
            authorization = "Bearer " + authorization;
        }
        headers.set("Authorization", authorization);
        headers.set("Accept", "application/json");
        headers.setContentType(org.springframework.http.MediaType.APPLICATION_JSON);

        HttpEntity<String> entity = new HttpEntity<>(headers);

        try {
            ResponseEntity<Map> response = restTemplate.exchange(url, HttpMethod.GET, entity, Map.class);
            Map<String, Object> body = response.getBody();
            
            if (body != null && body.containsKey("data")) {
                return normalizarRespuesta((Map<String, Object>) body.get("data"));
            }
            return normalizarRespuesta(body);
        } catch (Exception e) {
            
            // Retorna un mapa de error en lugar de null
            Map<String, Object> errorResponse = new java.util.HashMap<>();
            errorResponse.put("error", true);
            errorResponse.put("mensaje", "No se pudo consultar el documento. Inténtalo nuevamente.");
            return errorResponse;
        }
    }

    private Map<String, Object> normalizarRespuesta(Map<String, Object> datos) {
        if (datos == null) {
            return new HashMap<>();
        }
        Map<String, Object> resultado = new HashMap<>(datos);
        String nombreCompleto = primerTexto(datos,
                "nombre_completo", "nombreCompleto", "razon_social", "razonSocial",
                "razon_social_completa", "nombre_o_razon_social", "nombreORazonSocial");

        if (nombreCompleto == null) {
            String nombres = primerTexto(datos, "nombres", "nombre");
            String apellidoPaterno = primerTexto(datos, "apellido_paterno", "apellidoPaterno");
            String apellidoMaterno = primerTexto(datos, "apellido_materno", "apellidoMaterno");
            String apellidos = primerTexto(datos, "apellidos");
            nombreCompleto = apellidos != null
                    ? unir(nombres, apellidos)
                    : unir(nombres, apellidoPaterno, apellidoMaterno);
        }

        if (nombreCompleto != null) {
            resultado.put("nombre_completo", nombreCompleto);
            resultado.put("nombreCompleto", nombreCompleto);
            resultado.put("razon_social", nombreCompleto);
            resultado.put("razonSocial", nombreCompleto);
        }
        return resultado;
    }

    private String primerTexto(Map<String, Object> datos, String... claves) {
        for (String clave : claves) {
            Object valor = datos.get(clave);
            if (valor != null && !valor.toString().isBlank()) {
                return valor.toString().trim();
            }
        }
        return null;
    }

    private String unir(String... partes) {
        StringBuilder resultado = new StringBuilder();
        for (String parte : partes) {
            if (parte != null && !parte.isBlank()) {
                if (!resultado.isEmpty()) resultado.append(' ');
                resultado.append(parte.trim());
            }
        }
        return resultado.isEmpty() ? null : resultado.toString().replaceAll("\\s+", " ");
    }
}
