package com.example.acceso.repository;

import com.example.acceso.model.Permiso;
import com.example.acceso.model.Perfil;
import com.example.acceso.model.Opcion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PermisoRepository extends JpaRepository<Permiso, Long> {

    List<Permiso> findByPerfil(Perfil perfil);

    Optional<Permiso> findByPerfilAndOpcion(Perfil perfil, Opcion opcion);

    List<Permiso> findByOpcion(Opcion opcion);
}