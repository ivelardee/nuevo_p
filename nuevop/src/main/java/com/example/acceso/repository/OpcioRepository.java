package com.example.acceso.repository;

import com.example.acceso.model.Opcion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface OpcioRepository extends JpaRepository<Opcion, Long> {

    Optional<Opcion> findByNombre(String nombre);
}