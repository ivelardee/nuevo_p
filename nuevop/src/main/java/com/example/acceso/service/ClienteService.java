package com.example.acceso.service;

import com.example.acceso.model.Cliente;
import com.example.acceso.repository.ClienteRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class ClienteService {

    @Autowired
    private ClienteRepository repository;

    public List<Cliente> listarTodos() {
        return repository.findAll().stream().filter(c -> c.getEstado() == null || c.getEstado() != 2).toList();
    }

    public void guardar(Cliente cliente) {
        repository.save(cliente);
    }

    public Cliente buscarPorId(Long id) {
        return repository.findById(id).orElse(null);
    }

    public void eliminar(Long id) {
        Cliente cliente = buscarPorId(id);
        if (cliente != null) {
            cliente.setEstado(2);
            repository.save(cliente);
        }
    }

    public Cliente buscarPorDocumento(String documento) {
        return repository.findByDocumento(documento).orElse(null);
    }
}
