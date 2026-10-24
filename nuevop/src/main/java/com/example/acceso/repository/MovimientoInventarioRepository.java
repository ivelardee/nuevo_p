package com.example.acceso.repository;

import com.example.acceso.model.MovimientoInventario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface MovimientoInventarioRepository extends JpaRepository<MovimientoInventario, Long> {
    List<MovimientoInventario> findByProductoIdOrderByFechaMovimientoDesc(Long productoId);
    boolean existsByVentaIdAndProductoIdAndMotivo(Long ventaId, Long productoId, String motivo);
    void deleteByVentaId(Long ventaId);
}
