package com.example.acceso.repository;

import com.example.acceso.model.SerieComprobante;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import jakarta.persistence.LockModeType;
import java.util.Optional;

@Repository
public interface SerieComprobanteRepository extends JpaRepository<SerieComprobante, Long> {
    Optional<SerieComprobante> findByNombreIgnoreCase(String nombre);
    Optional<SerieComprobante> findByCodigoIgnoreCase(String codigo);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from SerieComprobante s where s.id = :id")
    Optional<SerieComprobante> findByIdForUpdate(@Param("id") Long id);
}
