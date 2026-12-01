package cl.rmstore.products.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "usuarios")
public class Usuario {
    public enum Rol { ADMIN, VENDEDOR, CLIENTE }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(length = 9, unique = true)
    private String run;
    @Column(nullable = false, length = 50)
    private String nombre;
    @Column(nullable = false, length = 100)
    private String apellidos;
    @Column(nullable = false, unique = true, length = 100)
    private String email;
    @Column(nullable = false, length = 100)
    private String contrasenaHash;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private Rol rol;
    @Column(nullable = false, length = 100)
    private String region;
    @Column(nullable = false, length = 100)
    private String comuna;
    @Column(nullable = false, length = 300)
    private String direccion;
    @Version
    private long version;

    protected Usuario() {}

    public Usuario(String run) {
        this.run = run;
    }

    public void actualizarPerfil(String nombre, String apellidos, String email, Rol rol,
            String region, String comuna, String direccion) {
        this.nombre = nombre;
        this.apellidos = apellidos;
        this.email = email;
        this.rol = rol;
        this.region = region;
        this.comuna = comuna;
        this.direccion = direccion;
    }

    public Long getId() { return id; }
    public String getRun() { return run; }
    public String getNombre() { return nombre; }
    public String getApellidos() { return apellidos; }
    public String getEmail() { return email; }
    public Rol getRol() { return rol; }
    public String getRegion() { return region; }
    public String getComuna() { return comuna; }
    public String getDireccion() { return direccion; }
    public long getVersion() { return version; }
    public String getContrasenaHash() { return contrasenaHash; }
    public void setContrasenaHash(String contrasenaHash) { this.contrasenaHash = contrasenaHash; }
}
