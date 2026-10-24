package com.example.acceso.service;

import com.example.acceso.model.Perfil;
import com.example.acceso.model.Permiso;
import com.example.acceso.model.Opcion;
import com.example.acceso.repository.PermisoRepository;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.Optional;

@Service
public class PermisoService {

    private final PermisoRepository permisoRepository;

    public PermisoService(PermisoRepository permisoRepository) {
        this.permisoRepository = permisoRepository;
    }

    public List<Permiso> listarPorPerfil(Perfil perfil) {
        return permisoRepository.findByPerfil(perfil);
    }

    public Permiso guardarPermiso(Permiso permiso) {
        return permisoRepository.save(permiso);
    }

    public Optional<Permiso> buscarPorPerfilYOpcion(Perfil perfil, Opcion opcion) {
        return permisoRepository.findByPerfilAndOpcion(perfil, opcion);
    }

    public void eliminarPermiso(Long id) {
        permisoRepository.deleteById(id);
    }

    public Permiso buscarPorId(Long id) {
        return permisoRepository.findById(id).orElse(null);
    }


    public List<Permiso> listarTodos() {
        return permisoRepository.findAll();
    }

    public List<Permiso> buscarPorOpcion(Opcion opcion) {
        return permisoRepository.findByOpcion(opcion);
    }

    public boolean existePermiso(Perfil perfil, Opcion opcion) {
        return permisoRepository.findByPerfilAndOpcion(perfil, opcion).isPresent();
    }

    public void eliminarPermisosPorPerfil(Perfil perfil) {
        List<Permiso> permisos = permisoRepository.findByPerfil(perfil);
        if (permisos != null && !permisos.isEmpty()) {
            permisoRepository.deleteAll(permisos);
        }
    }
}