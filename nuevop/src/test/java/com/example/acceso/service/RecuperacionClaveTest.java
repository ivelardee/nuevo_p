package com.example.acceso.service;

import com.example.acceso.model.Usuario;
import com.example.acceso.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import java.security.SecureRandom;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@DataJpaTest(showSql=false, properties={"spring.config.import=", "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect", "spring.jpa.hibernate.ddl-auto=create-drop"})
@Import({UsuarioService.class, RecuperacionClaveTest.Config.class})
@Transactional(propagation=Propagation.NOT_SUPPORTED)
class RecuperacionClaveTest {
    @Autowired UsuarioService service;
    @Autowired UsuarioRepository usuarios;
    @MockitoBean CorreoService correo;
    @TestConfiguration static class Config {
        @Bean BCryptPasswordEncoder encoder(){return new BCryptPasswordEncoder();}
        @Bean SecureRandom random(){return new SecureRandom();}
    }
    private Usuario cuenta(){
        Usuario u=new Usuario();u.setUsuario("prueba-"+UUID.randomUUID());u.setNombre("Prueba");
        u.setCorreo(u.getUsuario()+"@example.invalid");u.setClave("hash-anterior");
        return usuarios.saveAndFlush(u);
    }
    @Test void falloDeCorreoConservaClaveYEstadoAnterior() throws Exception {
        Usuario u=cuenta();
        doThrow(new Exception("SMTP no disponible")).when(correo).enviarTexto(anyString(),anyString(),anyString());
        assertThrows(Exception.class,()->service.solicitarRecuperacionClave(u.getUsuario()));
        Usuario guardado=usuarios.findById(u.getId()).orElseThrow();
        assertEquals("hash-anterior",guardado.getClave());
        assertFalse(guardado.getDebeCambiarClave());
    }
    @Test void envioExitosoGuardaClaveTemporalYExigeCambiarla() throws Exception {
        Usuario u=cuenta();service.solicitarRecuperacionClave(u.getUsuario());
        Usuario guardado=usuarios.findById(u.getId()).orElseThrow();
        assertNotEquals("hash-anterior",guardado.getClave());assertTrue(guardado.getClave().startsWith("$2a$"));
        assertTrue(guardado.getDebeCambiarClave());
        verify(correo).enviarTexto(eq(u.getCorreo()),anyString(),anyString());
    }
}
