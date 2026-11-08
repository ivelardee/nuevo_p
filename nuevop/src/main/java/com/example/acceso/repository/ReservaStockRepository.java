package com.example.acceso.repository;
import com.example.acceso.model.ReservaStock;
import org.springframework.data.jpa.repository.*;
import jakarta.persistence.LockModeType;
import java.util.*;
public interface ReservaStockRepository extends JpaRepository<ReservaStock,Long> {
 @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select r from ReservaStock r where r.producto.id=:id order by r.id")
 List<ReservaStock> bloquearProducto(Long id);
}
