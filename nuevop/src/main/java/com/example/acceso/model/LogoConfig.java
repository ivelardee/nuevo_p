// src/main/java/com/example/acceso/model/LogoConfig.java
package com.example.acceso.model;

import jakarta.persistence.*;

@Entity
@Table(name = "logo_config")
public class LogoConfig {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(name = "ruta_logo")
    private String rutaLogo;

    @Column(name = "ruta_logo_catalogo")
    private String rutaLogoCatalogo;
    
    @Column(name = "nombre_empresa")
    private String nombreEmpresa = "Natural Time";

    private String slogan;
    private String telefono;
    private String correo;
    private String direccion;
    private String whatsapp;
    private String facebook;
    private String instagram;
    private String tiktok;
    private String youtube;

    @Column(name = "color_primario", length = 20)
    private String colorPrimario = "#087a42";

    @Column(name = "color_secundario", length = 20)
    private String colorSecundario = "#0ea5a3";

    // Getters y Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getRutaLogo() { return rutaLogo; }
    public void setRutaLogo(String rutaLogo) { this.rutaLogo = rutaLogo; }
    public String getNombreEmpresa() { return nombreEmpresa; }
    public void setNombreEmpresa(String nombreEmpresa) { this.nombreEmpresa = nombreEmpresa; }
    public String getRutaLogoCatalogo() { return rutaLogoCatalogo; }
    public void setRutaLogoCatalogo(String rutaLogoCatalogo) { this.rutaLogoCatalogo = rutaLogoCatalogo; }
    public String getSlogan() { return slogan; }
    public void setSlogan(String slogan) { this.slogan = slogan; }
    public String getTelefono() { return telefono; }
    public void setTelefono(String telefono) { this.telefono = telefono; }
    public String getCorreo() { return correo; }
    public void setCorreo(String correo) { this.correo = correo; }
    public String getDireccion() { return direccion; }
    public void setDireccion(String direccion) { this.direccion = direccion; }
    public String getWhatsapp() { return whatsapp; }
    public void setWhatsapp(String whatsapp) { this.whatsapp = whatsapp; }
    public String getFacebook() { return facebook; }
    public void setFacebook(String facebook) { this.facebook = facebook; }
    public String getInstagram() { return instagram; }
    public void setInstagram(String instagram) { this.instagram = instagram; }
    public String getTiktok() { return tiktok; }
    public void setTiktok(String tiktok) { this.tiktok = tiktok; }
    public String getYoutube() { return youtube; }
    public void setYoutube(String youtube) { this.youtube = youtube; }
    public String getColorPrimario() { return colorPrimario; }
    public void setColorPrimario(String colorPrimario) { this.colorPrimario = colorPrimario; }
    public String getColorSecundario() { return colorSecundario; }
    public void setColorSecundario(String colorSecundario) { this.colorSecundario = colorSecundario; }
}
