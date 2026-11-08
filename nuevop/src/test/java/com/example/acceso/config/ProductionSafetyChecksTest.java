package com.example.acceso.config;

import com.example.acceso.model.Usuario;
import com.example.acceso.repository.UsuarioRepository;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ProductionSafetyChecksTest {
    final UsuarioRepository users=mock(UsuarioRepository.class);
    final BCryptPasswordEncoder encoder=new BCryptPasswordEncoder(4);
    final MockEnvironment env=new MockEnvironment();
    ProductionSafetyChecks guard;
    @BeforeEach void preparar() {
        env.withProperty("server.servlet.session.cookie.secure","true")
           .withProperty("spring.jpa.hibernate.ddl-auto","validate")
           .withProperty("spring.datasource.username","natural_time");
        when(users.findByUsuario("admin")).thenReturn(Optional.empty());
        guard=new ProductionSafetyChecks(env,users,encoder);
    }
    @Test void primeraInstalacionExigeClaveYCorreoConfigurados() {
        assertThrows(IllegalStateException.class,()->guard.run(null));
        env.withProperty("app.admin.initial-password","Prueba-produccion-12345");
        assertThrows(IllegalStateException.class,()->guard.run(null));
        env.withProperty("app.admin.initial-email","admin@example.invalid");
        assertDoesNotThrow(()->guard.run(null));
        verify(users,never()).save(any());
    }
    @Test void administradorPredeterminadoYTextoPlanoSeRechazan() {
        var admin=new Usuario(); admin.setClave("admin123"); when(users.findByUsuario("admin")).thenReturn(Optional.of(admin));
        assertThrows(IllegalStateException.class,()->guard.run(null));
        admin.setClave(encoder.encode("admin123"));
        assertThrows(IllegalStateException.class,()->guard.run(null));
        admin.setClave(encoder.encode("Clave-privada-de-prueba-1234"));
        assertDoesNotThrow(()->guard.run(null));
    }
    @Test void produccionRechazaSeguridadDesactivadaYUsuarioRoot() {
        env.withProperty("spring.datasource.username","root");
        assertThrows(IllegalStateException.class,()->guard.run(null));
        env.withProperty("spring.datasource.username","natural_time").withProperty("app.security.enforce","false");
        assertThrows(IllegalStateException.class,()->guard.run(null));
    }
}
