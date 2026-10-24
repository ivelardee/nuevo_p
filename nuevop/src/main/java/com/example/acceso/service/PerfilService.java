package com.example.acceso.service;

import com.example.acceso.model.Perfil;
import com.example.acceso.model.Opcion;
import com.example.acceso.model.Permiso;
import com.example.acceso.repository.PerfilRepository;
import com.example.acceso.repository.OpcioRepository;
import com.example.acceso.repository.PermisoRepository;
import com.example.acceso.repository.UsuarioRepository;
import com.example.acceso.util.NombreValidator;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class PerfilService {

    private final PerfilRepository perfilRepository;
    private final OpcioRepository opcioRepository;
    private final PermisoRepository permisoRepository;
    private final UsuarioRepository usuarioRepository;

    public PerfilService(PerfilRepository perfilRepository, OpcioRepository opcioRepository,
                         PermisoRepository permisoRepository, UsuarioRepository usuarioRepository) {
        this.perfilRepository = perfilRepository;
        this.opcioRepository = opcioRepository;
        this.permisoRepository = permisoRepository;
        this.usuarioRepository = usuarioRepository;
    }

    public List<Perfil> listarTodos() {
        return perfilRepository.findAll().stream().filter(p -> p.getEstado() == null || p.getEstado() != 2).toList();
    }

    public Perfil buscarPorId(Long id) {
        return perfilRepository.findById(id).orElse(null);
    }

    public Perfil guardarPerfil(Perfil perfil) {
        perfil.setNombre(NombreValidator.validarNombre(perfil.getNombre(), "nombre del perfil", 80));
        return perfilRepository.save(perfil);
    }

    public void eliminarPerfil(Long id) {
        Perfil perfil = buscarPorId(id);
        if (perfil == null) {
            return;
        }

        long usuariosAsignados = usuarioRepository.countByPerfil(perfil);
        if (usuariosAsignados > 0) {
            throw new IllegalStateException("No se puede eliminar el perfil porque existen usuarios asignados.");
        }

        perfil.setEstado(2);
        perfil.setActivo(false);
        perfilRepository.save(perfil);
    }

    public Perfil cambiarEstado(Long id) {
        Perfil perfil = buscarPorId(id);
        if (perfil == null) {
            return null;
        }
        perfil.setActivo(!perfil.getActivo());
        return guardarPerfil(perfil);
    }

    public List<Opcion> listarTodosOpciones() {
        return opcioRepository.findAll();
    }

    public Opcion guardarOpcion(Opcion opcion) {
        return opcioRepository.save(opcion);
    }

    public Opcion buscarOpcionPorId(Long id) {
        return opcioRepository.findById(id).orElse(null);
    }
}
