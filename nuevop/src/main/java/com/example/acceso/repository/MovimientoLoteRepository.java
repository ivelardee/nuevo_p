package com.example.acceso.repository;
import com.example.acceso.model.MovimientoLote;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface MovimientoLoteRepository extends JpaRepository<MovimientoLote,Long> {
 List<MovimientoLote> findByVentaIdAndLoteProductoIdAndTipoOrderByIdAsc(Long ventaId,Long productoId,String tipo);
}
