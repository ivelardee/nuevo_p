package com.example.acceso.repository;
import com.example.acceso.model.MovimientoUbicacion;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface MovimientoUbicacionRepository extends JpaRepository<MovimientoUbicacion, Long> {
    List<MovimientoUbicacion> findByUbicacionIdOrderByFechaDesc(Long ubicacionId);
    List<MovimientoUbicacion> findByMotivoAndFechaGreaterThanEqualAndFechaLessThanOrderByFechaDesc(String motivo, java.time.LocalDateTime inicio, java.time.LocalDateTime fin);
    boolean existsByUbicacionIdAndProductoId(Long ubicacionId, Long productoId);
}
