package com.example.acceso.dto;

/** Datos recibidos desde la capa de presentación para registrar o actualizar un cliente. */
public class ClienteDTO {
    private String nombre;
    private String documento;
    private String celular;
    private String correo;
    private String direccion;

    public ClienteDTO() { }

    public ClienteDTO(String nombre, String documento, String celular, String correo, String direccion) {
        this.nombre = nombre;
        this.documento = documento;
        this.celular = celular;
        this.correo = correo;
        this.direccion = direccion;
    }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getDocumento() { return documento; }
    public void setDocumento(String documento) { this.documento = documento; }
    public String getCelular() { return celular; }
    public void setCelular(String celular) { this.celular = celular; }
    public String getCorreo() { return correo; }
    public void setCorreo(String correo) { this.correo = correo; }
    public String getDireccion() { return direccion; }
    public void setDireccion(String direccion) { this.direccion = direccion; }
}
