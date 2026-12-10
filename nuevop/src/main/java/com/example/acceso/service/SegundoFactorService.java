package com.example.acceso.service;

import com.example.acceso.model.Usuario;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class SegundoFactorService {
    public static final String CANAL_CORREO = "correo";
    public static final String CANAL_CELULAR = "celular";

    private final SecureRandom secureRandom;
    private final PasswordEncoder passwordEncoder;
    private final Duration twoFactorCodeTtl;
    private final CorreoService correoService;
    private final CodigoCelularService codigoCelularService;
    private final Clock clock = Clock.systemDefaultZone();
    private final Map<String, RetoSegundoFactor> retos = new ConcurrentHashMap<>();

    public SegundoFactorService(SecureRandom secureRandom,
                                PasswordEncoder passwordEncoder,
                                Duration twoFactorCodeTtl,
                                CorreoService correoService,
                                CodigoCelularService codigoCelularService) {
        this.secureRandom = secureRandom;
        this.passwordEncoder = passwordEncoder;
        this.twoFactorCodeTtl = twoFactorCodeTtl;
        this.correoService = correoService;
        this.codigoCelularService = codigoCelularService;
    }

    public ResultadoEnvio enviarCodigo(String sessionId, Usuario usuario, String canal) {
        validarCanalDisponible(usuario, canal);
        String codigo = generarCodigo();
        retos.put(sessionId, new RetoSegundoFactor(
                usuario.getId(),
                passwordEncoder.encode(codigo),
                Instant.now(clock).plus(twoFactorCodeTtl),
                canal
        ));

        if (CANAL_CORREO.equals(canal)) {
            try {
                correoService.enviarTexto(usuario.getCorreo(), "Codigo de verificacion - Natural Time",
                        "Tu codigo de verificacion es: " + codigo + "\n\nVence en " + twoFactorCodeTtl.toMinutes() + " minutos.");
            } catch (Exception e) {
                retos.remove(sessionId);
                throw new IllegalStateException("No se pudo enviar el codigo por correo: " + mensajeCorreo(e), e);
            }
            return new ResultadoEnvio("Codigo enviado a " + enmascararCorreo(usuario.getCorreo()) + ".", null);
        }

        try {
            codigoCelularService.enviarCodigo(usuario.getCelular(), codigo);
        } catch (RuntimeException e) {
            retos.remove(sessionId);
            throw e;
        }
        return new ResultadoEnvio("Solicitud de SMS aceptada para " + enmascararCelular(usuario.getCelular()) + ". Espera a recibir el codigo.", null);
    }

    public boolean verificarCodigo(String sessionId, Long usuarioId, String codigoIngresado) {
        RetoSegundoFactor reto = retos.get(sessionId);
        if (reto == null || !reto.usuarioId().equals(usuarioId)) {
            return false;
        }
        if (Instant.now(clock).isAfter(reto.expiraEn())) {
            retos.remove(sessionId);
            return false;
        }
        boolean coincide = codigoIngresado != null && passwordEncoder.matches(codigoIngresado.trim(), reto.codigoHash());
        if (coincide) {
            retos.remove(sessionId);
        }
        return coincide;
    }

    public void limpiar(String sessionId) {
        retos.remove(sessionId);
    }

    public boolean tieneCorreo(Usuario usuario) {
        return usuario != null && usuario.getCorreo() != null && !usuario.getCorreo().isBlank();
    }

    public boolean tieneCelular(Usuario usuario) {
        return usuario != null && usuario.getCelular() != null && !usuario.getCelular().isBlank();
    }

    public String enmascararCorreo(String correo) {
        if (correo == null || correo.isBlank() || !correo.contains("@")) {
            return "";
        }
        String[] partes = correo.split("@", 2);
        String nombre = partes[0];
        if (nombre.isBlank()) {
            return "***@" + partes[1];
        }
        String visible = nombre.length() <= 2 ? nombre.substring(0, 1) : nombre.substring(0, 2);
        return visible + "***@" + partes[1];
    }

    public String enmascararCelular(String celular) {
        if (celular == null || celular.isBlank()) {
            return "";
        }
        String numero = celular.replaceAll("\\D", "");
        if (numero.length() < 4) {
            return "****";
        }
        return "*****" + numero.substring(numero.length() - 4);
    }

    private void validarCanalDisponible(Usuario usuario, String canal) {
        if (CANAL_CORREO.equals(canal)) {
            if (!tieneCorreo(usuario)) {
                throw new IllegalArgumentException("El usuario no tiene correo registrado.");
            }
            return;
        }
        if (CANAL_CELULAR.equals(canal)) {
            if (!tieneCelular(usuario)) {
                throw new IllegalArgumentException("El usuario no tiene celular registrado.");
            }
            return;
        }
        throw new IllegalArgumentException("Selecciona un canal de verificacion valido.");
    }

    private String generarCodigo() {
        return String.format("%06d", secureRandom.nextInt(1_000_000));
    }

    private String mensajeCorreo(Throwable error) {
        Throwable causa = error;
        while (causa.getCause() != null) causa = causa.getCause();
        String mensaje = causa.getMessage();
        return mensaje == null || mensaje.isBlank() ? "verifica las credenciales SMTP" : mensaje;
    }

    public record ResultadoEnvio(String mensaje, String whatsappUrl) {}

    private record RetoSegundoFactor(Long usuarioId, String codigoHash, Instant expiraEn, String canal) {}
}
