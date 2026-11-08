package com.example.acceso.repository;

import com.example.acceso.model.Cliente;
import com.example.acceso.model.Pedido;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PedidoRepository extends JpaRepository<Pedido, Long> {
    List<Pedido> findByClienteOrderByFechaDescHoraDesc(Cliente cliente);
    List<Pedido> findAllByOrderByFechaDescHoraDesc();
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select p from Pedido p where p.id = :id")
    java.util.Optional<Pedido> bloquear(Long id);

    long countByEstado(String estado);
}
