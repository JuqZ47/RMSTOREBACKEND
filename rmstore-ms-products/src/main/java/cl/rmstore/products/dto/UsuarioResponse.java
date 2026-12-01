package cl.rmstore.products.dto;

import cl.rmstore.products.entity.Usuario;
import cl.rmstore.products.entity.Usuario.Rol;

public record UsuarioResponse(Long id, String run, String nombre, String apellidos, String email,
        Rol rol, String region, String comuna, String direccion) {
    public static UsuarioResponse de(Usuario usuario) {
        return new UsuarioResponse(usuario.getId(), usuario.getRun(), usuario.getNombre(),
                usuario.getApellidos(), usuario.getEmail(), usuario.getRol(), usuario.getRegion(),
                usuario.getComuna(), usuario.getDireccion());
    }
}
