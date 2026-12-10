package com.example.acceso.dao;

import com.example.acceso.dto.ClienteDTO;
import com.example.acceso.model.Cliente;
import java.util.List;
import java.util.Optional;

/** Contrato DAO para persistir clientes en la tabla clientes mediante JDBC. */
public interface ClienteDAO {
    List<Cliente> listarActivos();
    Optional<Cliente> buscarPorId(Long id);
    Long registrar(ClienteDTO datos);
    boolean actualizar(Long id, ClienteDTO datos);
    boolean inactivar(Long id);
}
