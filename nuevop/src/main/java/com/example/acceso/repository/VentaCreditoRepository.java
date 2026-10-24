package com.example.acceso.repository;

import com.example.acceso.model.VentaCredito;
import com.example.acceso.model.Venta;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface VentaCreditoRepository extends JpaRepository<VentaCredito, Long> {
    Optional<VentaCredito> findByVenta(Venta venta);
}
