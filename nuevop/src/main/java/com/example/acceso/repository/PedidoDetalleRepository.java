package com.example.acceso.repository;

import com.example.acceso.model.Pedido;
import com.example.acceso.model.PedidoDetalle;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PedidoDetalleRepository extends JpaRepository<PedidoDetalle, Long> {
    List<PedidoDetalle> findByPedido(Pedido pedido);
}
