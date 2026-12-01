package cl.rmstore.products.controller;

import cl.rmstore.products.dto.UsuarioRequest;
import cl.rmstore.products.dto.UsuarioResponse;
import cl.rmstore.products.service.JwtService;
import cl.rmstore.products.service.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Autenticación")
public class AuthController {
    private final UsuarioService usuarios;
    private final JwtService tokens;

    public AuthController(UsuarioService usuarios, JwtService tokens) {
        this.usuarios = usuarios;
        this.tokens = tokens;
    }

    @PostMapping("/login")
    @Operation(summary = "Iniciar sesión y obtener un JWT de 30 minutos")
    public Sesion login(@Valid @RequestBody Credenciales credenciales) {
        var usuario = usuarios.autenticar(credenciales.email(), credenciales.contrasena());
        var token = tokens.emitir(usuario);
        return new Sesion(token.getTokenValue(), token.getExpiresAt(), UsuarioResponse.de(usuario));
    }

    @PostMapping("/registro")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Registrar una cuenta de cliente")
    public UsuarioResponse registrar(@Valid @RequestBody UsuarioRequest datos) {
        return usuarios.registrar(datos);
    }

    public record Credenciales(@NotBlank @Email @Size(max = 100) String email,
            @Schema(accessMode = Schema.AccessMode.WRITE_ONLY) @NotBlank @Size(max = 72) String contrasena) {}

    public record Sesion(String token, Instant expiraEn, UsuarioResponse usuario) {}
}
