package com.example.acceso.service;

import com.example.acceso.model.Usuario;
import java.security.SecureRandom;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SegundoFactorServiceTest {
    private final SecureRandom random = mock(SecureRandom.class);
    private final CodigoCelularService sms = mock(CodigoCelularService.class);
    private final SegundoFactorService service = new SegundoFactorService(random, new BCryptPasswordEncoder(4),
            Duration.ofMinutes(5), mock(CorreoService.class), sms);
    private Usuario usuario() {
        var usuario = new Usuario(); usuario.setId(1L); usuario.setCelular("999888777"); return usuario;
    }
    @Test void falloSmsInvalidaElRetoInclusoTrasUnEnvioAnterior() {
        when(random.nextInt(1_000_000)).thenReturn(123456, 654321);
        service.enviarCodigo("sesion", usuario(), "celular");
        doThrow(new IllegalStateException("No configurado")).when(sms).enviarCodigo(anyString(), anyString());
        assertThrows(IllegalStateException.class, () -> service.enviarCodigo("sesion", usuario(), "celular"));
        assertFalse(service.verificarCodigo("sesion", 1L, "123456"));
        assertFalse(service.verificarCodigo("sesion", 1L, "654321"));
    }
    @Test void codigoAceptadoSoloFuncionaUnaVez() {
        when(random.nextInt(1_000_000)).thenReturn(123456);
        service.enviarCodigo("sesion", usuario(), "celular");
        assertFalse(service.verificarCodigo("sesion", 2L, "123456"));
        assertTrue(service.verificarCodigo("sesion", 1L, "123456"));
        assertFalse(service.verificarCodigo("sesion", 1L, "123456"));
    }
}
