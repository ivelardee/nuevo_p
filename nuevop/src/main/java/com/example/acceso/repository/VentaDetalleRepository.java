package com.example.acceso.repository;

import com.example.acceso.model.Venta;
import com.example.acceso.model.VentaDetalle;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface VentaDetalleRepository extends JpaRepository<VentaDetalle, Long> {
    List<VentaDetalle> findByVenta(Venta venta);
    List<VentaDetalle> findByVentaIdInOrderByVentaIdAscIdAsc(java.util.Collection<Long> ids);

    @Query("""
            select d
            from VentaDetalle d
            join fetch d.venta
            left join fetch d.producto
            """)
    List<VentaDetalle> findAllForReport();

    @Query("""
            select d
            from VentaDetalle d
            join fetch d.venta v
            join fetch d.producto p
            where p.id = :productoId
            order by v.fecha desc, v.hora desc
            """)
    List<VentaDetalle> findByProductoIdOrderByVentaFechaDescVentaHoraDesc(Long productoId);
}
