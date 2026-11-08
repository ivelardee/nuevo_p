package com.example.acceso;
import com.example.acceso.service.IntegracionesService;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
@SpringBootTest(properties={"spring.jpa.hibernate.ddl-auto=validate","spring.flyway.enabled=false","app.mercadopago.enabled=false"})
@EnabledIfSystemProperty(named="test.integraciones",matches="true")
class IntegracionesExternasTest {
    @Autowired IntegracionesService integraciones;
    @Test void correoAutorizado() throws Exception {
        String destino=System.getProperty("test.correo.destino","");
        Assumptions.assumeTrue(!destino.isBlank(),"Falta destinatario autorizado.");
        Assumptions.assumeTrue(Boolean.TRUE.equals(integraciones.estado().get("correoConfigurado")),"Falta configurar SMTP.");
        integraciones.probarCorreo(destino);
    }
    @Test void cuentaSandboxSinCobrar() {
        Assumptions.assumeTrue(Boolean.TRUE.equals(integraciones.estado().get("pagoConfigurado")),"Faltan credenciales de Mercado Pago.");
        Assumptions.assumeFalse(Boolean.TRUE.equals(integraciones.estado().get("pagoReal")),"La cuenta configurada no es de pruebas.");
        integraciones.verificarSandbox();
    }
}
