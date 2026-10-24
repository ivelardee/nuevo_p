package com.example.acceso.repository;

import com.example.acceso.model.Cliente;
import com.example.acceso.model.Pedido;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PedidoRepository extends JpaRepository<Pedido, Long> {
    List<Pedido> findByClienteOrderByFechaDescHoraDesc(Cliente cliente);
    List<Pedido> findAllByOrderByFechaDescHoraDesc();
    long countByEstado(String estado);
}
