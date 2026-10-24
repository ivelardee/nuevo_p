package com.example.acceso.repository;

import com.example.acceso.model.Cuota;
import com.example.acceso.model.VentaCredito;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.time.LocalDate;
import java.util.List;

@Repository
public interface CuotaRepository extends JpaRepository<Cuota, Long> {
    
    /**
     * Obtener cuotas de un crédito ordenadas por número de cuota
     */
    List<Cuota> findByVentaCreditoOrderByNumeroCuotaAsc(VentaCredito ventaCredito);
    
    /**
     * Obtener cuotas anteriores a un número específico
     */
    List<Cuota> findByVentaCreditoAndNumeroCuotaLessThanOrderByNumeroCuota(VentaCredito ventaCredito, Integer numeroCuota);
    
    /**
     * Obtener cuotas pendientes de un crédito
     */
    List<Cuota> findByVentaCreditoAndEstado(VentaCredito ventaCredito, String estado);
    
    /**
     * Obtener cuotas vencidas (fecha de vencimiento anterior a la fecha actual y estado pendiente)
     */
    @org.springframework.data.jpa.repository.Query("SELECT c FROM Cuota c WHERE c.fechaVencimiento < CURRENT_DATE AND c.estado = 'PENDIENTE'")
    List<Cuota> findCuotasVencidas();

    @EntityGraph(attributePaths = {"ventaCredito", "ventaCredito.venta"})
    List<Cuota> findByEstadoAndFechaVencimientoLessThanEqualOrderByFechaVencimientoAsc(
            String estado, LocalDate fechaLimite);
}
