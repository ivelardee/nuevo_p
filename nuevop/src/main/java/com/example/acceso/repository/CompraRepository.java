package com.example.acceso.repository;

import com.example.acceso.model.Compra;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface CompraRepository extends JpaRepository<Compra, Long> {
    @EntityGraph(attributePaths = {"proveedor", "usuario", "detalles", "detalles.producto"})
    List<Compra> findAllByOrderByFechaDesc();
    boolean existsByProveedorId(Long proveedorId);
    boolean existsByNumeroComprobante(String numeroComprobante);
}
