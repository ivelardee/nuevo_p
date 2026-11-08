package com.example.acceso.config;
import com.example.acceso.service.ConciliacionLotesService;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.*;
@Configuration
@ConditionalOnProperty(name="app.lotes.enabled",havingValue="true")
public class VerificacionLotesConfig {
    @Bean ApplicationRunner verificarLotesConciliados(ConciliacionLotesService lotes) {
        return args -> { if(!lotes.diferencias().isEmpty())throw new IllegalStateException("No se puede activar el control de lotes: hay cantidades sin conciliar por producto y sede. Inicia con LOTES_ENABLED=false y completa la preparación en Operación."); };
    }
}
