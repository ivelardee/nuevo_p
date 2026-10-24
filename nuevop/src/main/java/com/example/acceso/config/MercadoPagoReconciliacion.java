package com.example.acceso.config;

import com.example.acceso.service.MercadoPagoService;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

@Configuration
@EnableScheduling
public class MercadoPagoReconciliacion {
    private final MercadoPagoService pagos;

    public MercadoPagoReconciliacion(MercadoPagoService pagos) { this.pagos = pagos; }

    @Scheduled(fixedDelayString = "${app.mercadopago.reconcile-delay-ms:31000}", initialDelay = 31000)
    public void actualizar() { pagos.reconciliarPendientes(); }
}
