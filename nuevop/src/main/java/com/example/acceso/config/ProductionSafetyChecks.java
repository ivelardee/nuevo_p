package com.example.acceso.config;

import com.example.acceso.repository.UsuarioRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.core.env.Environment;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

/** Impide publicar una instalación con el acceso inicial predeterminado. No modifica cuentas. */
@Component
@Profile("prod")
@Order(Ordered.HIGHEST_PRECEDENCE)
public class ProductionSafetyChecks implements ApplicationRunner {
    private final Environment env;
    private final UsuarioRepository usuarios;
    private final BCryptPasswordEncoder encoder;
    public ProductionSafetyChecks(Environment env, UsuarioRepository usuarios, BCryptPasswordEncoder encoder) {
        this.env=env; this.usuarios=usuarios; this.encoder=encoder;
    }
    @Override public void run(ApplicationArguments args) {
        if (!env.getProperty("app.security.enforce",Boolean.class,true)
            || !env.getProperty("server.servlet.session.cookie.secure",Boolean.class,false)
            || !"validate".equals(env.getProperty("spring.jpa.hibernate.ddl-auto")))
            throw new IllegalStateException("Producción requiere autenticación, cookies Secure y validación del esquema.");
        if ("root".equalsIgnoreCase(env.getProperty("spring.datasource.username","")))
            throw new IllegalStateException("Configura un usuario propio de base de datos para producción.");
        var admin=usuarios.findByUsuario("admin");
        if (admin.isEmpty()) {
            String clave=env.getProperty("app.admin.initial-password","");
            if (clave.length()<16 || "CAMBIAR".equalsIgnoreCase(clave) || clave.toUpperCase(java.util.Locale.ROOT).contains("CONFIGURAR"))
                throw new IllegalStateException("La primera instalación requiere ADMIN_INITIAL_PASSWORD de al menos 16 caracteres.");
            String correo=env.getProperty("app.admin.initial-email","");
            if (!correo.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+"))
                throw new IllegalStateException("Configura ADMIN_INITIAL_EMAIL antes de crear el administrador.");
        } else {
            String hash=admin.get().getClave();
            if (hash == null || !hash.matches("^\\$2[aby]\\$.*"))
                throw new IllegalStateException("El administrador debe tener contraseña BCrypt antes del despliegue.");
            if (encoder.matches("admin123",hash))
                throw new IllegalStateException("Cambia la contraseña predeterminada del administrador antes del despliegue.");
        }
    }
}
