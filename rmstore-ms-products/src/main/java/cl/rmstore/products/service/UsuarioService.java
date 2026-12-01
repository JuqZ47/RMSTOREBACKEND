package cl.rmstore.products.service;

import cl.rmstore.products.dto.UsuarioRequest;
import cl.rmstore.products.dto.UsuarioResponse;
import cl.rmstore.products.entity.Usuario;
import cl.rmstore.products.entity.Usuario.Rol;
import cl.rmstore.products.exception.ApiException;
import cl.rmstore.products.repository.UsuarioRepository;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;

@Service
public class UsuarioService {
    private final UsuarioRepository repository;
    private final PasswordEncoder passwords;

    public UsuarioService(UsuarioRepository repository, PasswordEncoder passwords) {
        this.repository = repository;
        this.passwords = passwords;
    }

    @Transactional(readOnly = true)
    public Usuario autenticar(String email, String contrasena) {
        String clave = limpiar(contrasena);
        return repository.findByEmail(normalizarEmail(email))
                .filter(usuario -> clave.getBytes(StandardCharsets.UTF_8).length <= 72
                        && passwords.matches(clave, usuario.getContrasenaHash()))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Correo o contraseña incorrectos."));
    }

    @Transactional
    public UsuarioResponse registrar(UsuarioRequest datos) {
        String clave = limpiar(datos.contrasena());
        if (clave.length() > 10) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "La contraseña de registro debe tener de 4 a 10 caracteres.");
        }
        if (limpiar(datos.region()).isEmpty() || limpiar(datos.comuna()).isEmpty() || limpiar(datos.direccion()).isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Completa la región, la comuna y la dirección.");
        }
        return crear(datos, Rol.CLIENTE);
    }

    @Transactional
    public UsuarioResponse crearAdministrado(UsuarioRequest datos) {
        return crear(datos, rolRequerido(datos));
    }

    @Transactional(readOnly = true)
    public List<UsuarioResponse> listar() {
        return repository.findAll(Sort.by("nombre", "id")).stream().map(UsuarioResponse::de).toList();
    }

    @Transactional(readOnly = true)
    public UsuarioResponse obtener(Long id) {
        return UsuarioResponse.de(buscar(id));
    }

    @Transactional
    public UsuarioResponse actualizar(Long id, String solicitante, UsuarioRequest datos) {
        Usuario usuario = buscar(id);
        Rol rol = rolRequerido(datos);
        if (id.toString().equals(solicitante) && rol != usuario.getRol()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "No puedes cambiar el rol de tu propia cuenta.");
        }
        String email = correoDisponible(datos.email(), id);
        actualizarPerfil(usuario, datos, email, rol);
        if (!limpiar(datos.contrasena()).isEmpty()) {
            usuario.setContrasenaHash(hash(datos.contrasena()));
        }
        return UsuarioResponse.de(repository.saveAndFlush(usuario));
    }

    @Transactional
    public void eliminar(Long id, String solicitante) {
        if (id.toString().equals(solicitante)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "No puedes eliminar tu propia cuenta.");
        }
        repository.delete(buscar(id));
    }

    @Transactional
    public void inicializarAdmin(String correo, String contrasena) {
        if (contrasena.isBlank() || repository.existsByRol(Rol.ADMIN)) {
            return;
        }
        String email = normalizarEmail(correo);
        if (repository.findByEmail(email).isPresent()) {
            throw new IllegalStateException("El correo de inicialización corresponde a una cuenta existente.");
        }
        if (contrasena.trim().length() < 12 || email.isBlank()) {
            throw new IllegalStateException("Configura un correo y una contraseña inicial de al menos 12 caracteres.");
        }
        Usuario admin = new Usuario(null);
        admin.actualizarPerfil("Administrador", "RMSTORE", email, Rol.ADMIN, "", "", "");
        admin.setContrasenaHash(hash(contrasena));
        repository.save(admin);
    }

    private UsuarioResponse crear(UsuarioRequest datos, Rol rol) {
        String run = runValido(datos.run());
        if (repository.existsByRun(run)) {
            throw new ApiException(HttpStatus.CONFLICT, "Este RUN ya está registrado.");
        }
        String email = correoDisponible(datos.email(), null);
        Usuario usuario = new Usuario(run);
        actualizarPerfil(usuario, datos, email, rol);
        usuario.setContrasenaHash(hash(datos.contrasena()));
        return UsuarioResponse.de(repository.saveAndFlush(usuario));
    }

    private Usuario buscar(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Usuario no encontrado."));
    }

    private Rol rolRequerido(UsuarioRequest datos) {
        if (datos.rol() == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Selecciona el rol del usuario.");
        }
        return datos.rol();
    }

    private String correoDisponible(String correo, Long id) {
        String email = normalizarEmail(correo);
        if (!email.endsWith("@duoc.cl") && !email.endsWith("@profesor.duoc.cl") && !email.endsWith("@gmail.com")) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Correo debe terminar en @duoc.cl, @profesor.duoc.cl o @gmail.com.");
        }
        if (repository.findByEmail(email).filter(usuario -> !usuario.getId().equals(id)).isPresent()) {
            throw new ApiException(HttpStatus.CONFLICT, "Este correo ya está registrado.");
        }
        return email;
    }

    private void actualizarPerfil(Usuario usuario, UsuarioRequest datos, String email, Rol rol) {
        usuario.actualizarPerfil(limpiar(datos.nombre()), limpiar(datos.apellidos()), email, rol,
                limpiar(datos.region()), limpiar(datos.comuna()), limpiar(datos.direccion()));
    }

    private String hash(String contrasena) {
        String clave = limpiar(contrasena);
        if (clave.length() < 4 || clave.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Usa una contraseña de al menos 4 caracteres y hasta 72 bytes.");
        }
        return passwords.encode(clave);
    }

    private String runValido(String valor) {
        String run = limpiar(valor).toUpperCase(Locale.ROOT);
        if (run.matches("[1-9][0-9]{5,7}[0-9K]")) {
            int suma = 0;
            for (int i = run.length() - 2, factor = 2; i >= 0; i--, factor = factor == 7 ? 2 : factor + 1) {
                suma += (run.charAt(i) - '0') * factor;
            }
            int dv = (11 - suma % 11) % 11;
            if (run.charAt(run.length() - 1) == (dv == 10 ? 'K' : '0' + dv)) {
                return run;
            }
        }
        throw new ApiException(HttpStatus.BAD_REQUEST, "RUN inválido. Escríbelo sin puntos ni guion.");
    }

    private String normalizarEmail(String email) {
        return limpiar(email).toLowerCase(Locale.ROOT);
    }

    private String limpiar(String valor) {
        return valor == null ? "" : valor.trim();
    }
}
