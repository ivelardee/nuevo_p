package com.example.acceso.repository;

import com.example.acceso.model.HistorialIngreso;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface HistorialIngresoRepository extends JpaRepository<HistorialIngreso, Long> {
    // Obtiene el historial ordenado desde el ingreso más reciente al más antiguo
    List<HistorialIngreso> findAllByOrderByFechaIngresoDesc();
}