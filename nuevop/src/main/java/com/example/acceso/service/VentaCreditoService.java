package com.example.acceso.service;

import com.example.acceso.model.*;
import com.example.acceso.repository.*;
import com.example.acceso.util.MetodoPagoUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class VentaCreditoService {
    
    @Autowired
    private VentaCreditoRepository ventaCreditoRepository;
    
    @Autowired
    private CuotaRepository cuotaRepository;
    
    @Autowired
    private VentaService ventaService;

    @Transactional
    public VentaCredito registrarCredito(Venta venta, Double pagoInicial, String metodoPagoInicial,
                                         Integer numeroCuotas, String intervaloPago, Double total) {
        throw new IllegalArgumentException("Las ventas a crédito están deshabilitadas. Solo se permite contado.");
    }
    
    /**
     * Buscar crÃ©dito por venta
     */
    public VentaCredito buscarPorVenta(Venta venta) {
        if (venta == null || venta.getId() == null) return null;
        return ventaCreditoRepository.findByVenta(venta).orElse(null);
    }
    
    /**
     * Obtener cuotas por venta crÃ©dito
     */
    public List<Cuota> obtenerCuotasPorVentaCredito(VentaCredito credito) {
        return cuotaRepository.findByVentaCreditoOrderByNumeroCuotaAsc(credito);
    }
    
    /**
     * Pagar una cuota
     */
    @Transactional
    public void pagarCuota(Long cuotaId, String medioPago) throws Exception {
        medioPago = MetodoPagoUtil.validar(medioPago);
        Cuota cuota = cuotaRepository.findById(cuotaId).orElse(null);
        if (cuota == null) {
            throw new Exception("Cuota no encontrada");
        }
        
        if (!"PENDIENTE".equals(cuota.getEstado())) {
            throw new Exception("La cuota no se puede pagar. Estado actual: " + cuota.getEstado());
        }
        
        // Validar que todas las cuotas anteriores estÃ©n pagadas
        VentaCredito credito = cuota.getVentaCredito();
        List<Cuota> cuotasAnteriores = cuotaRepository.findByVentaCreditoAndNumeroCuotaLessThanOrderByNumeroCuota(
            credito, cuota.getNumeroCuota()
        );
        
        for (Cuota cuotaAnterior : cuotasAnteriores) {
            if (!"PAGADO".equals(cuotaAnterior.getEstado())) {
                throw new Exception("No puede pagar esta cuota. Debe pagar primero la cuota " + 
                    cuotaAnterior.getNumeroCuota() + " que vence el " + cuotaAnterior.getFechaVencimiento());
            }
        }
        
        // Registrar el pago
        cuota.setEstado("PAGADO");
        cuota.setFechaPago(LocalDateTime.now());
        cuota.setMedioPago(medioPago);
        cuotaRepository.save(cuota);
        
        // Actualizar deuda restante
        double deudaActual = credito.getDeudaRestante() != null ? credito.getDeudaRestante() : 0;
        double montoCuota = cuota.getMonto() != null ? cuota.getMonto() : 0;
        double nuevaDeuda = Math.max(0, deudaActual - montoCuota);
        credito.setDeudaRestante(nuevaDeuda);
        
        if (nuevaDeuda <= 0) {
            credito.setEstado("PAGADO");
        }
        ventaCreditoRepository.save(credito);
        
        // Actualizar la deuda en la venta
        Venta venta = credito.getVenta();
        venta.setDeuda(Math.max(0, nuevaDeuda));
        ventaService.actualizarVenta(venta);
    }
}
