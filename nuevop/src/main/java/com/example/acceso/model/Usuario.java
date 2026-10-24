    package com.example.acceso.model;

    import jakarta.persistence.*;

    @Entity
    @Table(name = "usuarios")
    public class Usuario {
        @Column(name = "dni_trabajador", unique = true, length = 8)
        private String dniTrabajador;
        public String getDniTrabajador() { return dniTrabajador; }
        public void setDniTrabajador(String dni) { dniTrabajador = dni; }

        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;
        
        private String nombre;
        @Column(name="cuenta_sucursal")
        private Boolean cuentaSucursal = false;
        @Column(name="trabajador")
        private Boolean trabajador = false;
        public Boolean getCuentaSucursal() { return cuentaSucursal; }
        public void setCuentaSucursal(Boolean v) { cuentaSucursal=v; }
        public Boolean getTrabajador() { return trabajador; }
        public void setTrabajador(Boolean v) { trabajador=v; }

        // CORREGIDO: Mapeamos la propiedad de Java 'usuario' a la columna física 'username' de MySQL
        @Column(name = "username", unique = true, nullable = false) 
        private String usuario;
        
        @Column(name = "correo", unique = true)
        private String correo;

        @Column(name = "celular", length = 20)
        private String celular;
        
        @Column(name = "clave", nullable = false) 
        private String clave;

        @Column(name = "activo", nullable = false)
        private Boolean activo = true;

        @Column(nullable = false)
        private Integer estado = 1;

        @Column(name = "es_super_admin")
        private Boolean esSuperAdmin = false;

        @Column(name = "debe_cambiar_clave", nullable = false)
        private Boolean debeCambiarClave = false;

        @ManyToOne(fetch = FetchType.EAGER)
        @JoinColumn(name = "perfil_id")
        private Perfil perfil;

        @OneToOne(fetch = FetchType.EAGER)
        @JoinColumn(name = "cliente_id")
        private Cliente cliente;

        @ManyToOne(fetch = FetchType.EAGER)
        @JoinColumn(name = "ubicacion_inventario_id")
        private UbicacionInventario ubicacionInventario;

        @Column(name = "foto")
        private String foto;

        // Constructores
        public Usuario() {}

        public Usuario(String nombre, String usuario, String correo, String clave, Perfil perfil) {
            this.nombre = nombre;
            this.usuario = usuario;
            this.correo = correo;
            this.clave = clave;
            this.perfil = perfil;
        }

        // Getters y Setters
        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }

        public String getNombre() { return nombre; }
        public void setNombre(String nombre) { this.nombre = nombre; }

        public String getUsuario() { return usuario; }
        public void setUsuario(String usuario) { this.usuario = usuario; }

        public String getCorreo() { return correo; }
        public void setCorreo(String correo) { this.correo = correo; }

        public String getCelular() { return celular; }
        public void setCelular(String celular) { this.celular = celular; }

        public String getClave() { return clave; }
        public void setClave(String clave) { this.clave = clave; }

        public Boolean getActivo() { return activo; }
        public void setActivo(Boolean activo) { this.activo = activo; }
        public Integer getEstado() { return estado; }
        public void setEstado(Integer estado) { this.estado = estado; }

        public Perfil getPerfil() { return perfil; }
        public void setPerfil(Perfil perfil) { this.perfil = perfil; }

        public Cliente getCliente() { return cliente; }
        public void setCliente(Cliente cliente) { this.cliente = cliente; }
        public UbicacionInventario getUbicacionInventario() { return ubicacionInventario; }
        public void setUbicacionInventario(UbicacionInventario ubicacionInventario) { this.ubicacionInventario = ubicacionInventario; }

        public String getFoto() { return foto; }
        public void setFoto(String foto) { this.foto = foto; }

        public Boolean getEsSuperAdmin() { return esSuperAdmin; }
        public void setEsSuperAdmin(Boolean esSuperAdmin) { this.esSuperAdmin = esSuperAdmin; }

        public Boolean getDebeCambiarClave() { return debeCambiarClave; }
        public void setDebeCambiarClave(Boolean debeCambiarClave) { this.debeCambiarClave = debeCambiarClave; }
    }
