package com.example.acceso.repository;

import com.example.acceso.model.Cotizacion;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;

public interface CotizacionRepository extends JpaRepository<Cotizacion, Long> {
    @org.springframework.data.jpa.repository.Modifying(flushAutomatically=true)
    @org.springframework.data.jpa.repository.Query("update Cotizacion c set c.estado = 'CONVERTIDA' where c.id = :id and upper(c.estado) = 'ACTIVA' and (c.fechaVencimiento is null or c.fechaVencimiento >= :hoy)")
    int convertirSiActiva(@org.springframework.data.repository.query.Param("id") Long id,
                         @org.springframework.data.repository.query.Param("hoy") LocalDate hoy);
    List<Cotizacion> findByFechaBetweenOrderByIdDesc(LocalDate desde, LocalDate hasta);
    List<Cotizacion> findAllByOrderByIdDesc();
    long countByFecha(LocalDate fecha);
}
