package com.example.acceso.service;

import com.example.acceso.model.SerieComprobante;
import com.example.acceso.repository.SerieComprobanteRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class SerieComprobanteService {
    @Autowired
    private SerieComprobanteRepository repository;

    public List<SerieComprobante> listarTodos() {
        return repository.findAll();
    }
    public static boolean esNotaVenta(SerieComprobante serie) {
        return serie != null && "Nota de Venta".equalsIgnoreCase(serie.getNombre());
    }
    public List<SerieComprobante> listarNotasVenta() {
        return repository.findAll().stream().filter(SerieComprobanteService::esNotaVenta)
                .filter(s -> Boolean.TRUE.equals(s.getActivo())).toList();
    }

    public SerieComprobante buscarPorId(Long id) {
        return repository.findById(id).orElse(null);
    }
    
    public SerieComprobante guardar(SerieComprobante serie) {
        return repository.save(serie);
    }
}
