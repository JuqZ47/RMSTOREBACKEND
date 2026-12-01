package cl.rmstore.products.service;

import cl.rmstore.products.config.SecurityConfig;
import cl.rmstore.products.entity.Usuario;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

@Service
public class JwtService {
    private static final Duration VIGENCIA = Duration.ofMinutes(30);
    private final JwtEncoder encoder;

    public JwtService(JwtEncoder encoder) {
        this.encoder = encoder;
    }

    public Jwt emitir(Usuario usuario) {
        Instant ahora = Instant.now();
        var claims = JwtClaimsSet.builder()
                .issuer(SecurityConfig.EMISOR)
                .audience(List.of(SecurityConfig.AUDIENCIA))
                .subject(usuario.getId().toString())
                .issuedAt(ahora)
                .expiresAt(ahora.plus(VIGENCIA))
                .claim("rol", usuario.getRol().name())
                .claim("ver", Long.toString(usuario.getVersion()))
                .build();
        return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims));
    }
}
