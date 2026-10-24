package com.example.acceso.repository;
import com.example.acceso.model.UbicacionInventario;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
public interface UbicacionInventarioRepository extends JpaRepository<UbicacionInventario, Long> {
    Optional<UbicacionInventario> findByCodigo(String codigo);
    Optional<UbicacionInventario> findFirstByTipo(UbicacionInventario.Tipo tipo);
    List<UbicacionInventario> findAllByOrderByTipoAscNombreAsc();
}
