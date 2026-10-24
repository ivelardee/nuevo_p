package com.example.acceso.service;

import jakarta.mail.internet.MimeMessage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import java.util.regex.Pattern;

@Service
public class CorreoService {
    private static final Pattern EMAIL = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    private final JavaMailSender mailSender;

    @Value("${spring.mail.username:}")
    private String remitente;

    @Value("${spring.mail.password:}")
    private String claveSmtp;

    public CorreoService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    public void enviarPdf(String destino, String asunto, String mensaje, String nombreArchivo, byte[] pdf) throws Exception {
        if (destino == null || destino.isBlank()) throw new IllegalArgumentException("Ingresa el correo de destino");
        if (!EMAIL.matcher(destino.trim()).matches()) throw new IllegalArgumentException("El correo de destino no es válido");
        if (remitente == null || remitente.isBlank()) {
            throw new IllegalStateException("Falta configurar MAIL_USERNAME con el correo remitente");
        }
        if (claveSmtp == null || claveSmtp.isBlank()) {
            throw new IllegalStateException("Falta configurar MAIL_PASSWORD con la clave de aplicación del correo remitente");
        }
        MimeMessage mime = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(mime, true, "UTF-8");
        helper.setFrom(remitente);
        helper.setTo(destino.trim());
        helper.setSubject(asunto);
        helper.setText(plantillaHtml(asunto, mensaje, "Adjuntamos el documento PDF para tu revision."), true);
        helper.addAttachment(nombreArchivo, () -> new java.io.ByteArrayInputStream(pdf), "application/pdf");
        mailSender.send(mime);
    }

    public void enviarTexto(String destino, String asunto, String mensaje) throws Exception {
        if (destino == null || destino.isBlank()) throw new IllegalArgumentException("Ingresa el correo de destino");
        if (!EMAIL.matcher(destino.trim()).matches()) throw new IllegalArgumentException("El correo de destino no es valido");
        if (remitente == null || remitente.isBlank()) {
            throw new IllegalStateException("Falta configurar MAIL_USERNAME con el correo remitente");
        }
        if (claveSmtp == null || claveSmtp.isBlank()) {
            throw new IllegalStateException("Falta configurar MAIL_PASSWORD con la clave de aplicacion del correo remitente");
        }
        MimeMessage mime = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(mime, false, "UTF-8");
        helper.setFrom(remitente);
        helper.setTo(destino.trim());
        helper.setSubject(asunto);
        helper.setText(plantillaHtml(asunto, mensaje, null), true);
        mailSender.send(mime);
    }

    private String plantillaHtml(String asunto, String mensaje, String nota) {
        String cuerpo = escaparHtml(mensaje == null ? "" : mensaje).replace("\n", "<br>");
        String notaHtml = nota == null || nota.isBlank()
                ? ""
                : "<div style=\"margin-top:18px;padding:12px 14px;background:#eef8f2;border-left:4px solid #087a42;color:#365442;font-size:13px;\">"
                + escaparHtml(nota) + "</div>";
        return "<!doctype html><html><body style=\"margin:0;padding:0;background:#f5f7f5;font-family:Segoe UI,Arial,sans-serif;color:#17231c;\">"
                + "<table role=\"presentation\" width=\"100%\" cellspacing=\"0\" cellpadding=\"0\" style=\"background:#f5f7f5;padding:28px 12px;\">"
                + "<tr><td align=\"center\"><table role=\"presentation\" width=\"100%\" cellspacing=\"0\" cellpadding=\"0\" style=\"max-width:620px;background:#ffffff;border:1px solid #e1e8e3;\">"
                + "<tr><td style=\"background:#087a42;color:#ffffff;padding:22px 26px;\">"
                + "<div style=\"font-size:13px;text-transform:uppercase;letter-spacing:.08em;font-weight:700;opacity:.9;\">Natural Time</div>"
                + "<h1 style=\"margin:8px 0 0;font-size:22px;line-height:1.25;\">" + escaparHtml(asunto) + "</h1>"
                + "</td></tr>"
                + "<tr><td style=\"padding:26px;font-size:15px;line-height:1.65;\">"
                + "<div>" + cuerpo + "</div>"
                + notaHtml
                + "<div style=\"margin-top:24px;padding-top:16px;border-top:1px solid #e5ece7;color:#6a756e;font-size:12px;\">"
                + "Este mensaje fue enviado automaticamente por el sistema de Natural Time."
                + "</div></td></tr></table></td></tr></table></body></html>";
    }

    private String escaparHtml(String texto) {
        return texto == null ? "" : texto
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}
