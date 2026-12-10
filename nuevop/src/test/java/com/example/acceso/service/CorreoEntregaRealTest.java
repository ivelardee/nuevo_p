package com.example.acceso.service;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.mail.MailAuthenticationException;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.test.util.ReflectionTestUtils;

/** Un unico correo a un destinatario expresamente autorizado; no arranca Spring ni conecta MySQL. */
@EnabledIfSystemProperty(named = "test.correo.entrega", matches = "true")
class CorreoEntregaRealTest {
    @Test void enviarUnMensajeAutorizado() throws Exception {
        String destination = System.getProperty("test.correo.destino", "");
        if (!destination.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+")) {
            throw new IllegalArgumentException("Indicar test.correo.destino autorizado.");
        }
        var props = new Properties();
        for (var path : List.of(Path.of("src/main/resources/application.properties"), Path.of("application-secrets.properties"))) {
            if (Files.exists(path)) try (var input = Files.newBufferedReader(path)) { props.load(input); }
        }
        var sender = new JavaMailSenderImpl();
        sender.setHost(value(props, "spring.mail.host"));
        sender.setPort(Integer.parseInt(value(props, "spring.mail.port")));
        sender.setUsername(value(props, "spring.mail.username"));
        sender.setPassword(value(props, "spring.mail.password"));
        var transport = new Properties();
        for (String name : props.stringPropertyNames()) {
            if (name.startsWith("spring.mail.properties.")) {
                transport.setProperty(name.substring("spring.mail.properties.".length()), value(props, name));
            }
        }
        transport.setProperty("mail.smtp.connectiontimeout", "10000");
        transport.setProperty("mail.smtp.timeout", "15000");
        transport.setProperty("mail.smtp.writetimeout", "15000");
        transport.setProperty("mail.debug", "false");
        sender.setJavaMailProperties(transport);
        var service = new CorreoService(sender);
        ReflectionTestUtils.setField(service, "remitente", sender.getUsername());
        ReflectionTestUtils.setField(service, "claveSmtp", sender.getPassword());
        String state;
        try {
            service.enviarTexto(destination, "Natural Time - prueba de correo autorizada",
                    "Este es el unico mensaje de prueba autorizado para verificar el correo de Natural Time.\n"
                    + "No contiene datos de clientes ni comprobantes.\n"
                    + "Si lo recibiste, confirma la recepcion en el chat donde solicitaste la verificacion.");
            state = "ACEPTADO_POR_SMTP";
        } catch (MailAuthenticationException error) {
            state = "CREDENCIALES_RECHAZADAS";
        } catch (Exception error) {
            state = "NO_CONFIRMADO_" + error.getClass().getSimpleName();
        }
        Files.createDirectories(Path.of("target"));
        Files.writeString(Path.of("target/entrega-correo-evidencia.json"),
                new com.fasterxml.jackson.databind.ObjectMapper().writerWithDefaultPrettyPrinter()
                        .writeValueAsString(Map.of("estado", state, "destinatario", destination, "intentos", 1)));
        if (!state.equals("ACEPTADO_POR_SMTP")) throw new AssertionError("Prueba de correo: " + state + ". No se reintenta automaticamente.");
    }
    private static String value(Properties props, String name) {
        String value = props.getProperty(name, "");
        if (value.startsWith("${") && value.endsWith("}")) {
            String[] parts = value.substring(2, value.length() - 1).split(":", 2);
            return System.getenv().getOrDefault(parts[0], parts.length == 2 ? parts[1] : "");
        }
        return value;
    }
}
