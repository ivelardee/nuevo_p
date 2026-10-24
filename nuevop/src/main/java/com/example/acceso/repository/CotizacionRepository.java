package com.example.acceso.repository;

import com.example.acceso.model.Cotizacion;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;

public interface CotizacionRepository extends JpaRepository<Cotizacion, Long> {
    List<Cotizacion> findByFechaBetweenOrderByIdDesc(LocalDate desde, LocalDate hasta);
    List<Cotizacion> findAllByOrderByIdDesc();
    long countByFecha(LocalDate fecha);
}
