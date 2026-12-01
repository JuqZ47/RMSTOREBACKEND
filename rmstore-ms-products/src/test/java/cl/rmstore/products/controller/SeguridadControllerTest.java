package cl.rmstore.products.controller;

import cl.rmstore.products.config.CorsConfig;
import cl.rmstore.products.config.SecurityConfig;
import cl.rmstore.products.entity.Usuario;
import cl.rmstore.products.entity.Usuario.Rol;
import cl.rmstore.products.repository.UsuarioRepository;
import cl.rmstore.products.service.JwtService;
import cl.rmstore.products.service.ProductoService;
import cl.rmstore.products.service.UsuarioService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = {AuthController.class, UsuarioController.class, ProductoController.class}, properties = {
        "app.jwt.secret=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=",
        "app.admin.password=",
        "app.cors-origin=http://localhost:5174, https://tienda.rmstore.example"
})
@Import({CorsConfig.class, SecurityConfig.class, JwtService.class, UsuarioService.class})
class SeguridadControllerTest {
    private static final String PRODUCTO = """
            {"id":"EFT-JWT","nombre":"Set de prueba","categoria":"Technic","precio":9990,"stock":5,"stockCritico":1}
            """;
    private static final String CUENTA = """
            {"run":"333333333","nombre":"Prueba","apellidos":"RMSTORE","email":"prueba@gmail.com",
             "region":"Región de Valparaíso","comuna":"Viña del Mar","direccion":"Dirección de prueba",
             "contrasena":"prueba123","rol":"ADMIN"}
            """;
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired JwtService tokens;
    @Autowired JwtEncoder encoder;
    @Autowired PasswordEncoder passwords;
    @MockitoBean UsuarioRepository usuarios;
    @MockitoBean ProductoService productos;
    private Usuario admin;
    private Usuario cliente;
    private Usuario vendedor;

    @BeforeEach
    void prepararUsuarios() {
        admin = usuario(1L, "admin@duoc.cl", Rol.ADMIN);
        cliente = usuario(2L, "cliente@gmail.com", Rol.CLIENTE);
        vendedor = usuario(3L, "vendedor@gmail.com", Rol.VENDEDOR);
    }

    @Test
    void loginEmiteTokenYAutorizaEscrituraAdmin() throws Exception {
        String respuesta = mvc.perform(json(post("/api/auth/login"), """
                {"email":"ADMIN@DUOC.CL","contrasena":"prueba123"}
                """)).andExpect(status().isOk())
                .andExpect(jsonPath("$.usuario.rol").value("ADMIN"))
                .andExpect(jsonPath("$.usuario.contrasenaHash").doesNotExist())
                .andExpect(jsonPath("$.expiraEn").exists())
                .andReturn().getResponse().getContentAsString();
        String token = mapper.readTree(respuesta).get("token").asText();

        var creado = new cl.rmstore.products.dto.ProductoResponse("EFT-JWT", "EFT-JWT", "Set de prueba",
                "Technic", 9990, 5, 1, "", "", List.of());
        when(productos.crear(any())).thenReturn(creado);
        mvc.perform(json(post("/api/productos").header("Authorization", "Bearer " + token), PRODUCTO))
                .andExpect(status().isCreated());
        mvc.perform(conToken(put("/api/productos/EFT-JWT"), admin)
                .contentType(MediaType.APPLICATION_JSON).content(PRODUCTO)).andExpect(status().isOk());
        mvc.perform(conToken(delete("/api/productos/EFT-JWT"), admin)).andExpect(status().isNoContent());
    }

    @Test
    void distingueCredencialesInvalidasYRolesSinPermiso() throws Exception {
        mvc.perform(json(post("/api/auth/login"), """
                {"email":"admin@duoc.cl","contrasena":"incorrecta"}
                """)).andExpect(status().isUnauthorized());
        mvc.perform(json(post("/api/productos"), PRODUCTO)).andExpect(status().isUnauthorized());
        mvc.perform(json(conToken(post("/api/productos"), cliente), PRODUCTO)).andExpect(status().isForbidden());
        mvc.perform(json(conToken(put("/api/productos/EFT-JWT"), vendedor), PRODUCTO)).andExpect(status().isForbidden());
        mvc.perform(conToken(delete("/api/productos/EFT-JWT"), vendedor)).andExpect(status().isForbidden());
        mvc.perform(conToken(get("/api/usuarios"), cliente)).andExpect(status().isForbidden());
        verifyNoInteractions(productos);
    }

    @Test
    void rechazaTokenCaducadoYCuentaQueCambio() throws Exception {
        var claims = JwtClaimsSet.builder().issuer(SecurityConfig.EMISOR)
                .audience(List.of(SecurityConfig.AUDIENCIA)).subject("1")
                .issuedAt(Instant.now().minusSeconds(2000)).expiresAt(Instant.now().minusSeconds(100))
                .claim("rol", "ADMIN").claim("ver", "0").build();
        String caducado = encoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
        mvc.perform(get("/api/usuarios").header("Authorization", "Bearer " + caducado))
                .andExpect(status().isUnauthorized());

        String token = tokens.emitir(admin).getTokenValue();
        ReflectionTestUtils.setField(admin, "version", 1L);
        mvc.perform(get("/api/usuarios").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void conservaLecturaPublicaYExigeSesionParaDescontarStock() throws Exception {
        mvc.perform(get("/api/productos")).andExpect(status().isOk());
        String items = """
                {"items":[{"id":"EFT-JWT","cantidad":1}]}
                """;
        mvc.perform(json(post("/api/productos/descontar-stock"), items)).andExpect(status().isUnauthorized());
        verify(productos, never()).descontarStock(any());
        for (Usuario cuenta : List.of(cliente, vendedor, admin)) {
            mvc.perform(json(conToken(post("/api/productos/descontar-stock"), cuenta), items))
                    .andExpect(status().isOk());
        }
    }

    @Test
    void corsAutorizaElOrigenConfiguradoYElEncabezadoBearer() throws Exception {
        mvc.perform(options("/api/productos/descontar-stock").header("Origin", "https://tienda.rmstore.example")
                        .header("Access-Control-Request-Method", "POST")
                        .header("Access-Control-Request-Headers", "Authorization,Content-Type"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "https://tienda.rmstore.example"))
                .andExpect(header().string("Access-Control-Allow-Headers", containsString("Authorization")));
        mvc.perform(options("/api/productos/descontar-stock").header("Origin", "https://otro.rmstore.example")
                        .header("Access-Control-Request-Method", "POST")
                        .header("Access-Control-Request-Headers", "Authorization"))
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
    }

    @Test
    void registroPublicoAsignaClienteYGuardaHash() throws Exception {
        when(usuarios.saveAndFlush(any())).thenAnswer(invocation -> {
            Usuario guardado = invocation.getArgument(0);
            org.junit.jupiter.api.Assertions.assertEquals(Rol.CLIENTE, guardado.getRol());
            org.junit.jupiter.api.Assertions.assertTrue(passwords.matches("prueba123", guardado.getContrasenaHash()));
            return guardado;
        });
        mvc.perform(json(post("/api/auth/registro"), CUENTA))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.rol").value("CLIENTE"))
                .andExpect(jsonPath("$.contrasenaHash").doesNotExist());
    }

    @Test
    void administraCuentaConTokenAdmin() throws Exception {
        when(usuarios.findAll(any(Sort.class))).thenReturn(List.of(cliente));
        when(usuarios.saveAndFlush(any())).thenAnswer(invocation -> invocation.getArgument(0));
        mvc.perform(conToken(get("/api/usuarios"), admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].contrasenaHash").doesNotExist());
        mvc.perform(conToken(get("/api/usuarios/2"), admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$.email").value("cliente@gmail.com"));
        mvc.perform(json(conToken(post("/api/usuarios"), admin), CUENTA.replace("ADMIN", "VENDEDOR")))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.rol").value("VENDEDOR"));
        mvc.perform(json(conToken(put("/api/usuarios/2"), admin), CUENTA.replace("ADMIN", "VENDEDOR")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.rol").value("VENDEDOR"));
        mvc.perform(conToken(delete("/api/usuarios/2"), admin)).andExpect(status().isNoContent());
        mvc.perform(conToken(delete("/api/usuarios/1"), admin)).andExpect(status().isForbidden());
    }

    private Usuario usuario(Long id, String email, Rol rol) {
        var usuario = new Usuario("111111111");
        ReflectionTestUtils.setField(usuario, "id", id);
        usuario.actualizarPerfil("Cuenta", "RMSTORE", email, rol, "", "", "");
        usuario.setContrasenaHash(passwords.encode("prueba123"));
        when(usuarios.findById(id)).thenReturn(Optional.of(usuario));
        when(usuarios.findByEmail(email)).thenReturn(Optional.of(usuario));
        return usuario;
    }

    private MockHttpServletRequestBuilder conToken(MockHttpServletRequestBuilder request, Usuario usuario) {
        return request.header("Authorization", "Bearer " + tokens.emitir(usuario).getTokenValue());
    }

    private MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String body) {
        return request.contentType(MediaType.APPLICATION_JSON).content(body);
    }
}
