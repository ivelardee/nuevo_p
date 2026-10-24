package com.example.acceso.service;

import com.example.acceso.model.Cliente;
import com.example.acceso.model.Cuota;
import com.example.acceso.model.Venta;
import com.example.acceso.model.VentaCredito;
import com.example.acceso.repository.CuotaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CobranzaServiceTest {
    @Mock CuotaRepository cuotaRepository;
    @Mock ClienteService clienteService;
    @Mock CorreoService correoService;
    @InjectMocks CobranzaService cobranzaService;

    private Cuota cuota;
    private Cliente cliente;

    @BeforeEach
    void preparar() {
        Venta venta = new Venta();
        venta.setId(10L);
        venta.setDocumentoCliente("75203384");
        venta.setNombreCliente("Irwin Velarde");
        venta.setNumeroDocumento("B001-1");

        VentaCredito credito = new VentaCredito();
        credito.setVenta(venta);

        cuota = new Cuota();
        cuota.setId(5L);
        cuota.setVentaCredito(credito);
        cuota.setNumeroCuota(1);
        cuota.setFechaVencimiento(LocalDate.now().plusDays(7));
        cuota.setMonto(3.0);
        cuota.setEstado("PENDIENTE");

        cliente = new Cliente();
        cliente.setDocumento("75203384");
        cliente.setNombre("Irwin Velarde");

        lenient().when(cuotaRepository.findById(5L)).thenReturn(Optional.of(cuota));
        lenient().when(clienteService.buscarPorDocumento("75203384")).thenReturn(cliente);
    }

    @Test
    void normalizaCelularPeruanoConPrefijoYGeneraWhatsapp() {
        CobranzaService.AlertaCobranza alerta =
                cobranzaService.registrarContacto(5L, "whatsapp", "+51 987 654 321");

        assertEquals("987654321", cliente.getCelular());
        assertTrue(alerta.getWhatsappUrl().startsWith("https://wa.me/51987654321?text="));
        verify(clienteService).guardar(cliente);
    }

    @Test
    void rechazaCelularQueNoEmpiezaConNueve() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> cobranzaService.registrarContacto(5L, "whatsapp", "887654321"));

        assertTrue(error.getMessage().contains("empiece con 9"));
        verify(clienteService, never()).guardar(any());
    }

    @Test
    void rechazaCorreoInvalido() {
        assertThrows(IllegalArgumentException.class,
                () -> cobranzaService.registrarContacto(5L, "correo", "correo-sin-dominio"));

        verify(clienteService, never()).guardar(any());
    }

    @Test
    void noPermiteModificarContactoDeCuotaPagada() {
        cuota.setEstado("PAGADO");

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> cobranzaService.registrarContacto(5L, "correo", "cliente@correo.com"));

        assertTrue(error.getMessage().contains("ya no esta pendiente"));
        verify(clienteService, never()).guardar(any());
    }

    @Test
    void contactosAntiguosInvalidosSeTratanComoFaltantes() {
        cliente.setCorreo("correo-invalido");
        cliente.setCelular("123");
        when(cuotaRepository.findByEstadoAndFechaVencimientoLessThanEqualOrderByFechaVencimientoAsc(
                eq("PENDIENTE"), any(LocalDate.class))).thenReturn(List.of(cuota));

        CobranzaService.AlertaCobranza alerta = cobranzaService.obtenerResumen(7).getAlertas().getFirst();

        assertNull(alerta.getCorreo());
        assertNull(alerta.getCelular());
        assertNull(alerta.getWhatsappUrl());
    }
}
