package com.example.acceso.repository;
import com.example.acceso.model.LoteStock;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface LoteStockRepository extends JpaRepository<LoteStock,Long> {
 List<LoteStock> findByProductoIdAndUbicacionIdOrderByVencimientoAscIdAsc(Long productoId,Long ubicacionId);
 Optional<LoteStock> findByProductoIdAndUbicacionIdAndCodigo(Long productoId,Long ubicacionId,String codigo);
 List<LoteStock> findByProductoIdAndUbicacionCodigoOrderByVencimientoAscIdAsc(Long productoId,String codigo);
 List<LoteStock> findByCantidadGreaterThanOrderByVencimientoAsc(int cantidad);
}
