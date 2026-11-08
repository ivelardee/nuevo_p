package com.example.acceso.repository;
import com.example.acceso.model.CajaSesion;
import org.springframework.data.jpa.repository.*;
import jakarta.persistence.LockModeType;
import java.util.*;
public interface CajaSesionRepository extends JpaRepository<CajaSesion, Long>, JpaSpecificationExecutor<CajaSesion> {
 List<CajaSesion> findByOperadorIdAndAbiertaTrue(Long operadorId);
 List<CajaSesion> findTop50ByAbiertaFalseOrderByFechaCierreDesc();
 boolean existsByTiendaIdAndAbiertaTrue(Long tiendaId);
 @Lock(LockModeType.PESSIMISTIC_WRITE)
 @Query("select c from CajaSesion c where c.id = :id")
 Optional<CajaSesion> bloquear(Long id);
}
