package com.example.acceso.repository;

import com.example.acceso.model.Cotizacion;
import com.example.acceso.model.CotizacionDetalle;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface CotizacionDetalleRepository extends JpaRepository<CotizacionDetalle, Long> {
    List<CotizacionDetalle> findByCotizacion(Cotizacion cotizacion);
}
