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
    @org.springframework.beans.factory.annotation.Autowired(required=false) private com.example.acceso.service.AuditoriaService auditoria;

    @org.springframework.beans.factory.annotation.Autowired private PermisoService permisosService;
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

    @org.springframework.transaction.annotation.Transactional
    public Perfil guardarConOpciones(Perfil perfil,List<Long> opcionesIds) {
        Perfil guardado=guardarPerfil(perfil);
        if(opcionesIds!=null && !opcionesIds.isEmpty()) {
            if(opcionesIds.stream().anyMatch(java.util.Objects::isNull))throw new IllegalArgumentException("Opcion invalida.");
            var permisos=opcionesIds.stream().map(id->java.util.Map.<String,Object>of("opcionId",id,"permiso","ver")).toList();
            permisosService.reemplazar(guardado.getId(),permisos);
        }
        return guardado;
    }

    @org.springframework.transaction.annotation.Transactional
    public Perfil guardarPerfil(Perfil perfil) {
        boolean nuevo = perfil.getId() == null;
        perfil.setNombre(NombreValidator.validarNombre(perfil.getNombre(), "nombre del perfil", 80));
        Perfil existente = nuevo ? null : perfilRepository.findById(perfil.getId()).orElseThrow(()->new IllegalArgumentException("Perfil no encontrado."));
        if(existente!=null && Boolean.TRUE.equals(existente.getEsSuperAdmin()))throw new IllegalArgumentException("El perfil protegido no se puede modificar.");
        if("administrador".equalsIgnoreCase(perfil.getNombre()))throw new IllegalArgumentException("El nombre Administrador esta reservado para el perfil del sistema.");
        perfil.setEsSuperAdmin(false);
        Perfil guardado = perfilRepository.save(perfil);
        if(auditoria!=null) auditoria.registrar(auditoria.actual(), nuevo ? "Perfil creado" : "Perfil modificado", "perfil/"+guardado.getId(), null, "Nombre="+guardado.getNombre()+" activo="+guardado.getActivo());
        return guardado;
    }

    @org.springframework.transaction.annotation.Transactional
    public void eliminarPerfil(Long id) {
        Perfil perfil = buscarPorId(id);
        if (perfil == null) {
            return;
        }

        if(Boolean.TRUE.equals(perfil.getEsSuperAdmin()))throw new IllegalArgumentException("El perfil protegido no se puede eliminar.");
        long usuariosAsignados = usuarioRepository.countByPerfil(perfil);
        if (usuariosAsignados > 0) {
            throw new IllegalStateException("No se puede eliminar el perfil porque existen usuarios asignados.");
        }

        perfil.setEstado(2);
        perfil.setActivo(false);
        perfilRepository.save(perfil);
        if(auditoria!=null) auditoria.registrar(auditoria.actual(), "Perfil eliminado", "perfil/"+id, null, "Nombre="+perfil.getNombre());
    }

    @org.springframework.transaction.annotation.Transactional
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
