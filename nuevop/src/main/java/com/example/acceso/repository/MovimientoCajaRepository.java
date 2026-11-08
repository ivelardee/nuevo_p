package com.example.acceso.repository;
import com.example.acceso.model.MovimientoCaja;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface MovimientoCajaRepository extends JpaRepository<MovimientoCaja,Long> {
 List<MovimientoCaja> findByCajaIdOrderByFechaDesc(Long cajaId);
}
