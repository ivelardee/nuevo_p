package com.example.acceso.service;
import org.springframework.stereotype.Service;
import org.springframework.core.env.Environment;
import java.util.Map;
@Service
public class IntegracionesService {
    private final Environment env; private final CorreoService correo; private final MercadoPagoClient pagos;
    public IntegracionesService(Environment env,CorreoService correo,MercadoPagoClient pagos){this.env=env;this.correo=correo;this.pagos=pagos;}
    public Map<String,Object> estado(){return Map.of("correoConfigurado",!env.getProperty("spring.mail.username","").isBlank()&&!env.getProperty("spring.mail.password","").isBlank(),"pagoConfigurado",pagos.configurado(),"pagoReal",pagos.produccion());}
    public void probarCorreo(String destino)throws Exception {correo.enviarTexto(destino,"Natural Time — prueba de correo","Este es el mensaje de prueba solicitado para verificar el correo de Natural Time. No contiene datos de clientes ni comprobantes.");}
    public void verificarSandbox(){if(pagos.produccion())throw new IllegalArgumentException("Selecciona el ambiente TEST para esta comprobación.");pagos.verificarVendedor();}
}
