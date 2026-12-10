package com.example.acceso.service;

import com.example.acceso.model.Cliente;
import com.example.acceso.repository.ClienteRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class ClienteService {

    @Autowired
    private ClienteRepository repository;

    @Autowired
    private AuditoriaService auditoria;

    public List<Cliente> listarTodos() {
        return repository.findAll().stream().filter(c -> c.getEstado() == null || c.getEstado() != 2).toList();
    }

    @org.springframework.transaction.annotation.Transactional
    public void guardar(Cliente cliente) {
        boolean nuevo = cliente.getId() == null;
        String anterior = nuevo ? null : auditoria.anterior("cliente", cliente.getId());
        if(!nuevo) {
            Cliente persistido = repository.findById(cliente.getId()).orElseThrow(()->new IllegalArgumentException("Cliente no encontrado."));
            if(persistido!=cliente) {
                persistido.setNombre(cliente.getNombre());persistido.setDocumento(cliente.getDocumento());
                persistido.setCelular(cliente.getCelular());persistido.setCorreo(cliente.getCorreo());persistido.setDireccion(cliente.getDireccion());
                cliente=persistido;
            }
        }
        Cliente guardado = repository.save(cliente);
        auditoria.registrar(auditoria.actual(), nuevo ? "Cliente creado" : "Cliente modificado",
                "cliente/" + guardado.getId(), anterior, detalle(guardado));
    }

    private String detalle(Cliente cliente) {
        var datos = new java.util.LinkedHashMap<String,Object>();
        datos.put("nombre",cliente.getNombre());datos.put("documento",cliente.getDocumento());
        datos.put("celular",cliente.getCelular());datos.put("correo",cliente.getCorreo());
        datos.put("direccion",cliente.getDireccion());datos.put("estado",cliente.getEstado());
        return com.example.acceso.util.ActividadPresentacion.serializar(datos);
    }

    public Cliente buscarPorId(Long id) {
        return repository.findById(id).orElse(null);
    }

    @org.springframework.transaction.annotation.Transactional
    public void eliminar(Long id) {
        Cliente cliente = buscarPorId(id);
        if (cliente != null && !Integer.valueOf(2).equals(cliente.getEstado())) {
            String anterior = detalle(cliente);
            cliente.setEstado(2);
            repository.save(cliente);
            auditoria.registrar(auditoria.actual(), "Cliente eliminado", "cliente/" + id,
                    anterior, detalle(cliente));
        }
    }

    public Cliente buscarPorDocumento(String documento) {
        return repository.findByDocumento(documento).orElse(null);
    }
}
