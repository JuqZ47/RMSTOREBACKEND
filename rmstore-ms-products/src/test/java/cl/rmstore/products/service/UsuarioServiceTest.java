package cl.rmstore.products.service;

import cl.rmstore.products.dto.UsuarioRequest;
import cl.rmstore.products.entity.Usuario;
import cl.rmstore.products.entity.Usuario.Rol;
import cl.rmstore.products.exception.ApiException;
import cl.rmstore.products.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class UsuarioServiceTest {
    private final UsuarioRepository repository = mock(UsuarioRepository.class);
    private final BCryptPasswordEncoder passwords = new BCryptPasswordEncoder();
    private final UsuarioService service = new UsuarioService(repository, passwords);

    @Test
    void validaRunAntesDePersistir() {
        for (String run : new String[]{"11.111.111-1", "111111112", "x", null}) {
            var ex = assertThrows(ApiException.class,
                    () -> service.registrar(datos(run, "cliente@gmail.com", "clave123", Rol.CLIENTE)));
            assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
        }
        verifyNoInteractions(repository);
    }

    @Test
    void controlaDuplicados() {
        Usuario existente = new Usuario("111111111");
        org.springframework.test.util.ReflectionTestUtils.setField(existente, "id", 1L);
        when(repository.existsByRun("111111111")).thenReturn(true);
        when(repository.findByEmail("cliente@gmail.com")).thenReturn(Optional.of(existente));
        assertEquals(HttpStatus.CONFLICT, assertThrows(ApiException.class,
                () -> service.registrar(datos("111111111", "otro@gmail.com", "clave123", Rol.CLIENTE))).getStatus());
        assertEquals(HttpStatus.CONFLICT, assertThrows(ApiException.class,
                () -> service.registrar(datos("222222222", "CLIENTE@gmail.com", "clave123", Rol.CLIENTE))).getStatus());
        verify(repository, never()).saveAndFlush(any());
    }

    @Test
    void validaCorreoClaveYRol() {
        assertThrows(ApiException.class, () -> service.registrar(datos("111111111", "a@ejemplo.cl", "clave123", null)));
        assertThrows(ApiException.class, () -> service.registrar(datos("111111111", "a@gmail.com", "123", null)));
        assertThrows(ApiException.class, () -> service.registrar(datos("111111111", "a@gmail.com", "demasiadolarga", null)));
        assertThrows(ApiException.class, () -> service.crearAdministrado(datos("111111111", "a@gmail.com", "clave123", null)));
        assertThrows(ApiException.class, () -> service.crearAdministrado(datos("111111111", "a@gmail.com", "é".repeat(50), Rol.ADMIN)));
        assertThrows(ApiException.class, () -> service.registrar(new UsuarioRequest(
                "111111111", "Nombre", "Apellido", "a@gmail.com", "clave123", "", "", "", null)));
        verify(repository, never()).saveAndFlush(any());
    }

    @Test
    void inicializaAdminUnaVezConHash() {
        service.inicializarAdmin("admin@duoc.cl", "");
        service.inicializarAdmin("ADMIN@duoc.cl", "clave-local-de-prueba");
        when(repository.existsByRol(Rol.ADMIN)).thenReturn(true);
        service.inicializarAdmin("admin@duoc.cl", "otra-clave-local");
        var captor = ArgumentCaptor.forClass(Usuario.class);
        verify(repository, times(1)).save(captor.capture());
        Usuario admin = captor.getValue();
        assertEquals(Rol.ADMIN, admin.getRol());
        assertEquals("admin@duoc.cl", admin.getEmail());
        assertTrue(passwords.matches("clave-local-de-prueba", admin.getContrasenaHash()));
    }

    @Test
    void inicializacionRechazaCuentaExistenteYClaveDebil() {
        when(repository.findByEmail("cliente@gmail.com")).thenReturn(Optional.of(new Usuario("111111111")));
        assertThrows(IllegalStateException.class,
                () -> service.inicializarAdmin("cliente@gmail.com", "clave-local-de-prueba"));
        assertThrows(IllegalStateException.class,
                () -> service.inicializarAdmin("admin@duoc.cl", "corta"));
        verify(repository, never()).save(any());
    }

    @Test
    void conservaHashAlEditarSinClaveYProtegeRolPropio() {
        Usuario usuario = new Usuario("111111111");
        usuario.actualizarPerfil("Admin", "RMSTORE", "admin@duoc.cl", Rol.ADMIN, "", "", "");
        String hash = passwords.encode("clave-original");
        usuario.setContrasenaHash(hash);
        when(repository.findById(1L)).thenReturn(Optional.of(usuario));
        when(repository.saveAndFlush(usuario)).thenReturn(usuario);
        service.actualizar(1L, "1", datos("111111111", "admin@duoc.cl", "", Rol.ADMIN));
        assertEquals(hash, usuario.getContrasenaHash());
        assertEquals(HttpStatus.FORBIDDEN, assertThrows(ApiException.class,
                () -> service.actualizar(1L, "1", datos("111111111", "admin@duoc.cl", "", Rol.VENDEDOR))).getStatus());
        assertEquals(HttpStatus.NOT_FOUND, assertThrows(ApiException.class, () -> service.obtener(2L)).getStatus());
    }

    private UsuarioRequest datos(String run, String email, String contrasena, Rol rol) {
        return new UsuarioRequest(run, "Nombre", "Apellido", email, contrasena, "Región", "Comuna", "Dirección", rol);
    }
}
