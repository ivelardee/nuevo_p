package com.example.acceso.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.http.*;
import java.time.Duration;

@Component
public class MercadoPagoClient {
    private final String accessToken;
    private final boolean produccion;
    public boolean produccion(){return produccion;}
    private final HttpClient http=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    private final ObjectMapper json=new ObjectMapper();
    public MercadoPagoClient(@Value("${app.mercadopago.ambiente:TEST}") String ambiente,
        @Value("${app.mercadopago.test-access-token:}") String prueba,
        @Value("${app.mercadopago.access-token:}") String real) {
        if(!java.util.Set.of("TEST","PRODUCCION").contains(ambiente))throw new IllegalArgumentException("Ambiente Mercado Pago invalido");
        this.produccion="PRODUCCION".equals(ambiente);this.accessToken=produccion?real:prueba;
    }
    public static class Fallo extends RuntimeException {
        public final boolean definitivo;
        public Fallo(String mensaje,boolean definitivo) { super(mensaje); this.definitivo=definitivo; }
    }
    public void validarConfiguracion() {
        if(!configurado()) throw new Fallo("Falta configurar el Access Token del ambiente seleccionado",true);
    }
    public boolean configurado() { return accessToken != null && !accessToken.isBlank(); }
    public String verificarVendedor() {
        JsonNode user=peticion("/users/me",null,null);
        boolean test=false;
        for(JsonNode tag:user.path("tags")) if("test_user".equals(tag.asText())) test=true;
        if(test==produccion || !"MPE".equals(user.path("site_id").asText()))
            throw new Fallo("La cuenta configurada no es compatible con esta integración. Revisa las credenciales de Mercado Pago.",true);
        String id=user.path("id").asText();
        if(id.isBlank()) throw new Fallo("No se pudo verificar la cuenta de Mercado Pago",true);
        return id;
    }
    public JsonNode crear(String id,String solicitud) { return peticion("/v1/orders",id,solicitud); }
    public JsonNode reembolsar(String orden,String clave,String solicitud) {
        if(!orden.matches("[A-Za-z0-9_-]{1,80}"))throw new Fallo("Orden invalida",true);
        return peticion("/v1/orders/"+orden+"/refund",clave,solicitud);
    }
    public JsonNode consultar(String id) {
        if(!id.matches("[A-Za-z0-9_-]{1,80}")) throw new Fallo("Identificador de orden inválido",false);
        return peticion("/v1/orders/"+id,null,null);
    }
    static String codigoError(String body) {
        try {
            JsonNode r=new ObjectMapper().readTree(body);
            String codigo=r.path("errors").path(0).path("code").asText();
            if(codigo.isBlank()) codigo=r.path("error").asText();
            return java.util.Set.of("invalid_credentials","unauthorized","forbidden","bad_request",
                "invalid_access_token","invalid_token","invalid_card_token","invalid_payment_method",
                "invalid_payer","invalid_email","invalid_identification","invalid_total_amount",
                "invalid_amount","invalid_installments","invalid_test_user","invalid_users_involved",
                "malformed_request_json","unsupported_site","internal_error").contains(codigo)?codigo:"";
        } catch(Exception ex) { return ""; }
    }
    private JsonNode peticion(String path,String key,String body) {
        validarConfiguracion();
        try {
            var builder=HttpRequest.newBuilder(URI.create("https://api.mercadopago.com"+path))
                .timeout(Duration.ofSeconds(20)).header("Authorization","Bearer "+accessToken).header("Accept","application/json");
            if(body!=null) builder.header("Content-Type","application/json").header("X-Idempotency-Key",key).POST(HttpRequest.BodyPublishers.ofString(body));
            var response=http.send(builder.build(),HttpResponse.BodyHandlers.ofString());
            int status=response.statusCode();
            if(status<200 || status>=300) {
                // No devolver ni registrar el cuerpo del proveedor: puede contener datos sensibles.
                boolean definitivo=body!=null && (status==400 || status==401 || status==403 || status==422);
                String codigo=codigoError(response.body());
                String ayuda=switch(status) {
                    case 401 -> "El Access Token no es válido o ha vencido.";
                    case 403 -> "La aplicación o cuenta no tiene permiso para esta operación.";
                    case 400,422 -> "Revisa los datos del pago y la configuración de Mercado Pago.";
                    default -> "No se pudo completar la consulta al proveedor.";
                };
                throw new Fallo("Mercado Pago respondió HTTP "+status+(codigo.isEmpty()?"":" ("+codigo+")")+". "+ayuda,definitivo);
            }
            return json.readTree(response.body());
        } catch(Fallo ex) { throw ex; }
        catch(InterruptedException ex) { Thread.currentThread().interrupt(); throw new Fallo("La consulta fue interrumpida. Verifica el estado antes de reintentar.",false); }
        catch(Exception ex) { throw new Fallo("No se pudo confirmar la respuesta de Mercado Pago. Se consultará el mismo intento sin duplicar el pago.",false); }
    }
}
