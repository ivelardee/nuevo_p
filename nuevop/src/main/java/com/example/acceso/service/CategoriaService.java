package com.example.acceso.service;

import com.example.acceso.model.Categoria;
import com.example.acceso.repository.CategoriaRepository;
import com.example.acceso.util.NombreValidator;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class CategoriaService {
    @org.springframework.beans.factory.annotation.Autowired private AuditoriaService auditoria;
    private final CategoriaRepository repository;

    public CategoriaService(CategoriaRepository repository) {
        this.repository = repository;
    }

    public List<Categoria> listarTodas() {
        return repository.findAll().stream().filter(c -> c.getEstado() == null || c.getEstado() != 2).toList();
    }

    @org.springframework.transaction.annotation.Transactional
    public void guardar(Categoria categoria) {
        boolean nuevo=categoria.getId()==null;
        String antes=auditoria==null?null:auditoria.anterior("categoria",categoria.getId());
        categoria.setNombre(NombreValidator.validarNombre(categoria.getNombre(), "nombre de la categoria", 80));
        repository.save(categoria);
        if(auditoria!=null)auditoria.registrar(auditoria.actual(),nuevo?"Categoria creada":"Categoria modificada","categoria/"+categoria.getId(),antes,datos(categoria));
    }

    private String datos(Categoria c){return AuditoriaService.datos("nombre",c.getNombre(),"activo",c.getActivo(),"estado",c.getEstado());}

    public Categoria buscarPorId(Long id) {
    return repository.findById(id).orElse(null);
    }
    
    @org.springframework.transaction.annotation.Transactional
    public void eliminar(Long id) {
        Categoria categoria = buscarPorId(id);
        if (categoria != null) {
            String antes=datos(categoria);
            categoria.setEstado(2);
            repository.save(categoria);
            if(auditoria!=null)auditoria.registrar(auditoria.actual(),"Categoria eliminada","categoria/"+id,antes,datos(categoria));
        }
    }
}
