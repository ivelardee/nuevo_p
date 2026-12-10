package com.example.acceso.repository;

import com.example.acceso.model.Perfil;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface PerfilRepository extends JpaRepository<Perfil, Long> {
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select p from Perfil p where p.id = :id")
    Optional<Perfil> bloquear(@org.springframework.data.repository.query.Param("id") Long id);
    Optional<Perfil> findByNombreIgnoreCase(String nombre);
}
