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
    @org.springframework.beans.factory.annotation.Autowired(required=false) private AuditoriaService auditoria;

    @org.springframework.beans.factory.annotation.Autowired private com.example.acceso.repository.PerfilRepository perfiles;
    @org.springframework.beans.factory.annotation.Autowired private com.example.acceso.repository.OpcioRepository opciones;
    private final PermisoRepository permisoRepository;

    public PermisoService(PermisoRepository permisoRepository) {
        this.permisoRepository = permisoRepository;
    }

    public List<Permiso> listarPorPerfil(Perfil perfil) {
        return permisoRepository.findByPerfil(perfil);
    }

    @org.springframework.transaction.annotation.Transactional
    public Permiso guardarPermiso(Permiso permiso) {
        if(permiso.getPerfil()==null)throw new IllegalArgumentException("Perfil obligatorio.");
        Perfil perfil=editable(permiso.getPerfil().getId());
        if(permiso.getId()!=null){var previo=permisoRepository.findById(permiso.getId()).orElseThrow(()->new IllegalArgumentException("Permiso no encontrado."));if(!previo.getPerfil().getId().equals(perfil.getId()))throw new IllegalArgumentException("El permiso pertenece a otro perfil.");}
        if(permiso.getOpcion()==null)throw new IllegalArgumentException("Opcion obligatoria.");
        permiso.setPerfil(perfil);
        permiso.setOpcion(opciones.findById(permiso.getOpcion().getId()).orElseThrow(()->new IllegalArgumentException("Opcion no encontrada.")));
        Permiso guardado = permisoRepository.save(permiso);
        if(auditoria!=null) auditoria.registrar(auditoria.actual(),"Permisos modificados","perfil/"+guardado.getPerfil().getId(),null,"Modulo="+guardado.getOpcion().getNombre()+" ver="+guardado.isPuedeVer()+" crear="+guardado.isPuedeCrear()+" editar="+guardado.isPuedeEditar()+" eliminar="+guardado.isPuedeEliminar());
        return guardado;
    }

    public Optional<Permiso> buscarPorPerfilYOpcion(Perfil perfil, Opcion opcion) {
        return permisoRepository.findByPerfilAndOpcion(perfil, opcion);
    }

    @org.springframework.transaction.annotation.Transactional
    public void eliminarPermiso(Long id) { eliminarPermiso(id,null); }

    @org.springframework.transaction.annotation.Transactional
    public void eliminarPermiso(Long id,Long perfilId) {
        var permiso=permisoRepository.findById(id).orElseThrow(()->new IllegalArgumentException("Permiso no encontrado."));
        if(perfilId!=null&&!perfilId.equals(permiso.getPerfil().getId()))throw new IllegalArgumentException("El permiso pertenece a otro perfil.");
        Perfil perfil=editable(permiso.getPerfil().getId());
        String antes=descripcion(java.util.List.of(permiso));
        permisoRepository.delete(permiso);
        if(auditoria!=null)auditoria.registrar(auditoria.actual(),"Permiso eliminado","perfil/"+perfil.getId(),antes,"Permiso retirado");
    }

    private Perfil editable(Long id){
        if(id==null)throw new IllegalArgumentException("Perfil obligatorio.");
        var perfil=perfiles.bloquear(id).orElseThrow(()->new IllegalArgumentException("Perfil no encontrado."));
        if(Boolean.TRUE.equals(perfil.getEsSuperAdmin()))throw new IllegalArgumentException("No se pueden modificar los permisos del perfil protegido.");
        return perfil;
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

    @org.springframework.transaction.annotation.Transactional
    public void eliminarPermisosPorPerfil(Perfil perfil) {
        perfil=editable(perfil.getId());
        List<Permiso> permisos = permisoRepository.findByPerfil(perfil);
        if (permisos != null && !permisos.isEmpty()) {
            permisoRepository.deleteAll(permisos);
        }
    }
    @org.springframework.transaction.annotation.Transactional
    public void reemplazar(Long perfilId, Object solicitud) {
        if(perfilId==null || !(solicitud instanceof List<?> lista))throw new IllegalArgumentException("Perfil y lista de permisos obligatorios.");
        Perfil perfil=editable(perfilId);
        var nuevos=new java.util.LinkedHashMap<Long,Permiso>();
        for(Object entrada:lista){
            if(!(entrada instanceof java.util.Map<?,?> item))throw new IllegalArgumentException("Formato de permiso invalido.");
            Long id;
            try{id=Long.valueOf(String.valueOf(item.get("opcionId")));}catch(NumberFormatException e){throw new IllegalArgumentException("Opcion invalida.");}
            String tipo=String.valueOf(item.get("permiso"));
            if(!java.util.Set.of("ver","crear","editar","eliminar").contains(tipo))throw new IllegalArgumentException("Tipo de permiso invalido.");
            Permiso p=nuevos.get(id);
            if(p==null){p=new Permiso();p.setPerfil(perfil);p.setOpcion(opciones.findById(id).orElseThrow(()->new IllegalArgumentException("Opcion no encontrada: "+id)));nuevos.put(id,p);}
            switch(tipo){case "ver"->p.setPuedeVer(true);case "crear"->p.setPuedeCrear(true);case "editar"->p.setPuedeEditar(true);case "eliminar"->p.setPuedeEliminar(true);}
        }
        var anteriores=permisoRepository.findByPerfil(perfil);
        String antes=descripcion(anteriores);
        permisoRepository.deleteAll(anteriores);
        permisoRepository.flush();
        var guardados=permisoRepository.saveAllAndFlush(nuevos.values());
        perfil.setPermisos(new java.util.ArrayList<>(guardados));
        if(auditoria!=null)auditoria.registrar(auditoria.actual(),"Permisos modificados","perfil/"+perfilId,antes,descripcion(guardados));
    }
    private String descripcion(java.util.Collection<Permiso> permisos){
        var datos=new java.util.LinkedHashMap<String,Object>();
        for(var p:permisos)datos.put(p.getOpcion().getNombre(),"ver="+p.isPuedeVer()+", crear="+p.isPuedeCrear()+", editar="+p.isPuedeEditar()+", eliminar="+p.isPuedeEliminar());
        return com.example.acceso.util.ActividadPresentacion.serializar(datos);
    }

}