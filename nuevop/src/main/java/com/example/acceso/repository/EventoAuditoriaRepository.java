package com.example.acceso.repository;
import com.example.acceso.model.EventoAuditoria;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.*;
public interface EventoAuditoriaRepository extends JpaRepository<EventoAuditoria,Long>, org.springframework.data.jpa.repository.JpaSpecificationExecutor<EventoAuditoria> {
 Page<EventoAuditoria> findAllByOrderByFechaDesc(Pageable pageable);
}
