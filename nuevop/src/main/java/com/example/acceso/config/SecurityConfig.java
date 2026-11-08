package com.example.acceso.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.security.SecureRandom;
import java.time.Duration;

@Configuration
public class SecurityConfig {

    // La politica se conserva aunque la configuracion local no se distribuya.
    @Bean
    public org.springframework.boot.web.servlet.ServletContextInitializer sesionesConCookies() {
        return context -> context.setSessionTrackingModes(java.util.Set.of(jakarta.servlet.SessionTrackingMode.COOKIE));
    }

    /**
     * Bean de BCryptPasswordEncoder para encriptación de contraseñas
     * Strength: 10 (tiempo de procesamiento moderado para balance entre seguridad y performance)
     */
    @Bean(name = {"passwordEncoder", "bCryptPasswordEncoder"})
    public BCryptPasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(10);
    }

    /**
     * Generador criptograficamente seguro para codigos de doble verificacion.
     */
    @Bean
    public SecureRandom secureRandom() {
        return new SecureRandom();
    }

    /**
     * Tiempo de vida del codigo de doble verificacion.
     */
    @Bean
    public Duration twoFactorCodeTtl() {
        return Duration.ofMinutes(5);
    }
}
