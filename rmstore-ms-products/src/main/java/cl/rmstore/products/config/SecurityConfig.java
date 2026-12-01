package cl.rmstore.products.config;

import cl.rmstore.products.repository.UsuarioRepository;
import cl.rmstore.products.service.UsuarioService;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import jakarta.servlet.DispatcherType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.time.Duration;
import java.util.Base64;
import java.util.Objects;

import static org.springframework.security.config.Customizer.withDefaults;

@Configuration
@SecurityScheme(name = SecurityConfig.BEARER, type = SecuritySchemeType.HTTP,
        scheme = "bearer", bearerFormat = "JWT")
public class SecurityConfig {
    public static final String BEARER = "bearerAuth";
    public static final String EMISOR = "rmstore-productos";
    public static final String AUDIENCIA = "rmstore-api-productos";

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        var roles = new JwtGrantedAuthoritiesConverter();
        roles.setAuthoritiesClaimName("rol");
        roles.setAuthorityPrefix("ROLE_");
        var autenticacion = new JwtAuthenticationConverter();
        autenticacion.setJwtGrantedAuthoritiesConverter(roles);
        return http.cors(withDefaults())
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/auth/login", "/api/auth/registro").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/productos", "/api/productos/**").permitAll()
                        .requestMatchers(HttpMethod.HEAD, "/api/productos", "/api/productos/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/productos/descontar-stock")
                                .hasAnyRole("CLIENTE", "VENDEDOR", "ADMIN")
                        .requestMatchers("/api/productos", "/api/productos/**",
                                "/api/usuarios", "/api/usuarios/**").hasRole("ADMIN")
                        .anyRequest().denyAll())
                .oauth2ResourceServer(oauth -> oauth.jwt(jwt -> jwt.jwtAuthenticationConverter(autenticacion)))
                .build();
    }

    @Bean
    SecretKey claveJwt(@Value("${app.jwt.secret}") String secretoBase64) {
        byte[] clave = Base64.getDecoder().decode(secretoBase64);
        if (clave.length != 32) {
            throw new IllegalArgumentException("RMSTORE_JWT_SECRET debe contener 32 bytes en Base64.");
        }
        return new SecretKeySpec(clave, "HmacSHA256");
    }

    @Bean
    JwtEncoder jwtEncoder(SecretKey claveJwt) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(claveJwt));
    }

    @Bean
    JwtDecoder jwtDecoder(SecretKey claveJwt, UsuarioRepository usuarios) {
        var decoder = NimbusJwtDecoder.withSecretKey(claveJwt).macAlgorithm(MacAlgorithm.HS256).build();
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                new JwtTimestampValidator(Duration.ZERO),
                new JwtIssuerValidator(EMISOR),
                new JwtAudienceValidator(AUDIENCIA),
                new JwtClaimValidator<>(JwtClaimNames.EXP, Objects::nonNull),
                new JwtClaimValidator<>("ver", Objects::nonNull)));
        return token -> {
            Jwt jwt = decoder.decode(token);
            if (!sesionVigente(jwt, usuarios)) {
                throw new BadJwtException("La cuenta o su sesión ya no está vigente.");
            }
            return jwt;
        };
    }

    private boolean sesionVigente(Jwt jwt, UsuarioRepository usuarios) {
        try {
            return usuarios.findById(Long.parseLong(jwt.getSubject()))
                    .filter(usuario -> Long.toString(usuario.getVersion()).equals(jwt.getClaimAsString("ver")))
                    .isPresent();
        } catch (NumberFormatException ex) {
            return false;
        }
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    ApplicationRunner crearAdminInicial(UsuarioService usuarios, @Value("${app.admin.email}") String email,
            @Value("${app.admin.password}") String password) {
        return args -> usuarios.inicializarAdmin(email, password);
    }
}
