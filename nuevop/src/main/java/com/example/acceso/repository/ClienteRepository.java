package com.example.acceso.repository;

import com.example.acceso.model.Cliente;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface ClienteRepository extends JpaRepository<Cliente, Long> {
    
    // Método clave para verificar la existencia del cliente y evitar duplicados
    Optional<Cliente> findByDocumento(String documento);
    Optional<Cliente> findByCorreo(String correo);
}
