package com.example.acceso.repository;

import com.example.acceso.model.NotaCredito;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface NotaCreditoRepository extends JpaRepository<NotaCredito, Long> {
    Optional<NotaCredito> findByVentaId(Long ventaId);
    Optional<NotaCredito> findTopByOrderByIdDesc();
    List<NotaCredito> findAllByOrderByFechaDesc();
}
