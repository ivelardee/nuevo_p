package com.example.acceso.repository;
import com.example.acceso.model.InventarioUbicacion;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
public interface InventarioUbicacionRepository extends JpaRepository<InventarioUbicacion, Long> {
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select i from InventarioUbicacion i where i.producto.id = :productoId and i.ubicacion.id = :ubicacionId")
    Optional<InventarioUbicacion> bloquear(Long productoId, Long ubicacionId);
    Optional<InventarioUbicacion> findByProductoIdAndUbicacionId(Long productoId, Long ubicacionId);
    List<InventarioUbicacion> findByUbicacionIdOrderByProductoNombreAsc(Long ubicacionId);
    boolean existsByProductoIdAndUbicacionId(Long productoId, Long ubicacionId);
}
