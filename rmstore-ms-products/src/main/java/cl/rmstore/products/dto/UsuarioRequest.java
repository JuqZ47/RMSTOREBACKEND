package cl.rmstore.products.dto;

import cl.rmstore.products.entity.Usuario.Rol;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UsuarioRequest(
        @Size(max = 9) String run,
        @NotBlank @Size(max = 50) String nombre,
        @NotBlank @Size(max = 100) String apellidos,
        @NotBlank @Email @Size(max = 100) String email,
        @Schema(accessMode = Schema.AccessMode.WRITE_ONLY) @Size(max = 72) String contrasena,
        @Size(max = 100) String region,
        @Size(max = 100) String comuna,
        @Size(max = 300) String direccion,
        @Schema(description = "Asignado por el administrador. En el registro público se asigna CLIENTE.") Rol rol) {}
