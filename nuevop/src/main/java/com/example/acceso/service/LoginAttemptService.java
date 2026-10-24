package com.example.acceso.service;

import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class LoginAttemptService {

    private static final int MAX_INTENTOS = 5;
    private static final Duration BLOQUEO = Duration.ofMinutes(15);

    private final Map<String, IntentoLogin> intentos = new ConcurrentHashMap<>();

    public boolean estaBloqueado(String usuario, String ip) {
        IntentoLogin intento = intentos.get(clave(usuario, ip));
        if (intento == null || intento.bloqueadoHasta == null) {
            return false;
        }
        if (LocalDateTime.now().isAfter(intento.bloqueadoHasta)) {
            intentos.remove(clave(usuario, ip));
            return false;
        }
        return true;
    }

    public long minutosRestantes(String usuario, String ip) {
        IntentoLogin intento = intentos.get(clave(usuario, ip));
        if (intento == null || intento.bloqueadoHasta == null) {
            return 0;
        }
        return Math.max(1, Duration.between(LocalDateTime.now(), intento.bloqueadoHasta).toMinutes() + 1);
    }

    public boolean registrarFallo(String usuario, String ip) {
        String clave = clave(usuario, ip);
        IntentoLogin intento = intentos.computeIfAbsent(clave, key -> new IntentoLogin());
        intento.fallos++;
        if (intento.fallos >= MAX_INTENTOS) {
            intento.bloqueadoHasta = LocalDateTime.now().plus(BLOQUEO);
            return true;
        }
        return false;
    }

    public int intentosRestantes(String usuario, String ip) {
        IntentoLogin intento = intentos.get(clave(usuario, ip));
        int fallos = intento != null ? intento.fallos : 0;
        return Math.max(0, MAX_INTENTOS - fallos);
    }

    public void registrarExito(String usuario, String ip) {
        intentos.remove(clave(usuario, ip));
    }

    private String clave(String usuario, String ip) {
        String usuarioNormalizado = usuario == null ? "" : usuario.trim().toLowerCase();
        String ipNormalizada = ip == null ? "unknown" : ip;
        return usuarioNormalizado + "|" + ipNormalizada;
    }

    private static class IntentoLogin {
        private int fallos;
        private LocalDateTime bloqueadoHasta;
    }
}
