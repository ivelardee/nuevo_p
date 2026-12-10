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
    @org.springframework.beans.factory.annotation.Autowired private AuditoriaService auditoria;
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

    @org.springframework.transaction.annotation.Transactional
    public Proveedor guardar(Proveedor proveedor) {
        boolean nuevo=proveedor.getId()==null;
        String antes=auditoria==null?null:auditoria.anterior("proveedor",proveedor.getId());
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
        Proveedor guardado=repository.save(proveedor);
        if(auditoria!=null)auditoria.registrar(auditoria.actual(),nuevo?"Proveedor creado":"Proveedor modificado","proveedor/"+proveedor.getId(),antes,datos(proveedor));
        return guardado;
    }

    @org.springframework.transaction.annotation.Transactional
    public void cambiarEstado(Long id) {
        Proveedor proveedor = repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Proveedor no encontrado."));
        String antes=datos(proveedor);
        proveedor.setActivo(!Boolean.TRUE.equals(proveedor.getActivo()));
        repository.save(proveedor);
        if(auditoria!=null)auditoria.registrar(auditoria.actual(),"Estado de proveedor modificado","proveedor/"+id,antes,datos(proveedor));
    }

    @org.springframework.transaction.annotation.Transactional
    public void eliminar(Long id) {
        Proveedor proveedor = buscar(id);
        if (proveedor != null) {
            String antes=datos(proveedor);
            proveedor.setEstado(2);
            proveedor.setActivo(false);
            repository.save(proveedor);
            if(auditoria!=null)auditoria.registrar(auditoria.actual(),"Proveedor eliminado","proveedor/"+id,antes,datos(proveedor));
        }
    }

    private String datos(Proveedor p){return AuditoriaService.datos("nombre",p.getRazonSocial(),"documento",p.getDocumento(),"telefono",p.getTelefono(),"correo",p.getCorreo(),"direccion",p.getDireccion(),"activo",p.getActivo(),"estado",p.getEstado());}
    private String limpiar(String valor) {
        return valor == null || valor.isBlank() ? null : valor.trim().replaceAll("\\s+", " ");
    }
}
