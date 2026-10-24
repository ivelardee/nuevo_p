package com.example.acceso.service;

import com.example.acceso.model.Categoria;
import com.example.acceso.repository.CategoriaRepository;
import com.example.acceso.util.NombreValidator;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class CategoriaService {
    private final CategoriaRepository repository;

    public CategoriaService(CategoriaRepository repository) {
        this.repository = repository;
    }

    public List<Categoria> listarTodas() {
        return repository.findAll().stream().filter(c -> c.getEstado() == null || c.getEstado() != 2).toList();
    }

    public void guardar(Categoria categoria) {
        categoria.setNombre(NombreValidator.validarNombre(categoria.getNombre(), "nombre de la categoria", 80));
        repository.save(categoria);
    }

    public Categoria buscarPorId(Long id) {
    return repository.findById(id).orElse(null);
    }
    
    public void eliminar(Long id) {
        Categoria categoria = buscarPorId(id);
        if (categoria != null) {
            categoria.setEstado(2);
            repository.save(categoria);
        }
    }
}
