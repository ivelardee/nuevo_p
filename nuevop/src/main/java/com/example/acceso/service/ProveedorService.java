package com.example.acceso.service;

import com.example.acceso.model.Proveedor;
import com.example.acceso.repository.CompraRepository;
import com.example.acceso.repository.ProveedorRepository;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.regex.Pattern;

@Service
public class ProveedorService {
    private static final Pattern EMAIL = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    private final ProveedorRepository repository;
    private final CompraRepository compraRepository;

    public ProveedorService(ProveedorRepository repository, CompraRepository compraRepository) {
        this.repository = repository;
        this.compraRepository = compraRepository;
    }

    public List<Proveedor> listar() {
        return repository.findAll().stream().filter(p -> p.getEstado() == null || p.getEstado() != 2).toList();
    }
    public Proveedor buscar(Long id) { return repository.findById(id).orElse(null); }

    public Proveedor guardar(Proveedor proveedor) {
        proveedor.setDocumento(limpiar(proveedor.getDocumento()));
        proveedor.setRazonSocial(limpiar(proveedor.getRazonSocial()));
        proveedor.setTelefono(limpiar(proveedor.getTelefono()));
        proveedor.setCorreo(limpiar(proveedor.getCorreo()));
        proveedor.setDireccion(limpiar(proveedor.getDireccion()));
        if (proveedor.getDocumento() == null || !proveedor.getDocumento().matches("\\d{8}|\\d{11}")) {
            throw new IllegalArgumentException("El documento debe contener 8 digitos (DNI) u 11 digitos (RUC).");
        }
        if (proveedor.getRazonSocial() == null || proveedor.getRazonSocial().length() < 3 || proveedor.getRazonSocial().length() > 150) {
            throw new IllegalArgumentException("La razon social debe tener entre 3 y 150 caracteres.");
        }
        if (proveedor.getTelefono() != null && !proveedor.getTelefono().matches("\\d{7,9}")) {
            throw new IllegalArgumentException("El telefono debe contener entre 7 y 9 digitos.");
        }
        if (proveedor.getCorreo() != null && !EMAIL.matcher(proveedor.getCorreo()).matches()) {
            throw new IllegalArgumentException("Ingrese un correo valido.");
        }
        repository.findByDocumento(proveedor.getDocumento())
                .filter(actual -> !actual.getId().equals(proveedor.getId()))
                .ifPresent(actual -> { throw new IllegalArgumentException("Ya existe un proveedor con ese documento."); });
        if (proveedor.getActivo() == null) proveedor.setActivo(true);
        return repository.save(proveedor);
    }

    public void cambiarEstado(Long id) {
        Proveedor proveedor = repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Proveedor no encontrado."));
        proveedor.setActivo(!Boolean.TRUE.equals(proveedor.getActivo()));
        repository.save(proveedor);
    }

    public void eliminar(Long id) {
        Proveedor proveedor = buscar(id);
        if (proveedor != null) {
            proveedor.setEstado(2);
            proveedor.setActivo(false);
            repository.save(proveedor);
        }
    }

    private String limpiar(String valor) {
        return valor == null || valor.isBlank() ? null : valor.trim().replaceAll("\\s+", " ");
    }
}
