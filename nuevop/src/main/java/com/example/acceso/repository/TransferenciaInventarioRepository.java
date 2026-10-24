package com.example.acceso.repository;
import com.example.acceso.model.TransferenciaInventario;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface TransferenciaInventarioRepository extends JpaRepository<TransferenciaInventario, Long> {
    List<TransferenciaInventario> findAllByOrderByFechaDesc();
}
