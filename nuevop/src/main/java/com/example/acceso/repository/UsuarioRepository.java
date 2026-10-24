package com.example.acceso.repository;

import com.example.acceso.model.Perfil;
import com.example.acceso.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface UsuarioRepository extends JpaRepository<Usuario, Long> {
    Optional<Usuario> findByDniTrabajador(String dniTrabajador);
    // Sincronizado perfectamente con tu entidad y login
    Optional<Usuario> findByUsuario(String usuario);
    Optional<Usuario> findByCorreo(String correo);

    long countByPerfil(Perfil perfil);
}
