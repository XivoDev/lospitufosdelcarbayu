package com.xivodev.pitufoscarbayu.auth;

import com.jayway.jsonpath.JsonPath;
import com.xivodev.pitufoscarbayu.user.Role;
import com.xivodev.pitufoscarbayu.user.User;
import com.xivodev.pitufoscarbayu.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mysql.MySQLContainer;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "app.jwt.secret=clave-de-pruebas-con-mas-de-treinta-y-dos-caracteres",
        "app.jwt.expiration-minutes=15",
        "app.admin.email=admin@test.com",
        "app.admin.password=password-de-admin-123"
})
@AutoConfigureMockMvc
@Testcontainers
@Transactional
class AuthIntegrationTest {

    @Container
    @ServiceConnection
    static MySQLContainer mysql = new MySQLContainer("mysql:8.4");

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private JwtEncoder jwtEncoder;

    // ---------- Login ----------

    @Test
    void loginCorrectoDevuelveUnToken() throws Exception {
        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson("admin@test.com", "password-de-admin-123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.tokenType").value("Bearer"));
    }

    @Test
    void loginConPasswordIncorrectaDevuelve401() throws Exception {
        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson("admin@test.com", "otra-password")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void loginConEmailInexistenteDevuelve401() throws Exception {
        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson("nadie@test.com", "lo-que-sea")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void loginConCuentaDesactivadaDevuelve401() throws Exception {
        User user = createUser("baja@test.com", "password-123", Role.MEMBER);
        user.setEnabled(false);
        userRepository.saveAndFlush(user);

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson("baja@test.com", "password-123")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void loginConEmailMalFormadoDevuelve400() throws Exception {
        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson("esto-no-es-un-email", "password-123")))
                .andExpect(status().isBadRequest());
    }

    // ---------- Acceso con token ----------

    @Test
    void sinTokenSeDevuelve401() throws Exception {
        mockMvc.perform(get("/me"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void conTokenValidoSeIdentificaAlUsuarioYSuRol() throws Exception {
        String token = loginAndGetToken("admin@test.com", "password-de-admin-123");

        mockMvc.perform(get("/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("ADMIN"));
    }

    @Test
    void tokenConFirmaAlteradaSeRechazaCon401() throws Exception {
        String token = loginAndGetToken("admin@test.com", "password-de-admin-123");

        mockMvc.perform(get("/me").header("Authorization", "Bearer " + token + "x"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void tokenCaducadoSeRechazaCon401() throws Exception {
        Instant hace10Minutos = Instant.now().minus(10, ChronoUnit.MINUTES);
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("pitufoscarbayu")
                .subject("1")
                .issuedAt(hace10Minutos)
                .expiresAt(hace10Minutos.plus(5, ChronoUnit.MINUTES))
                .claim("role", "ADMIN")
                .build();
        String tokenCaducado = jwtEncoder
                .encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();

        mockMvc.perform(get("/me").header("Authorization", "Bearer " + tokenCaducado))
                .andExpect(status().isUnauthorized());
    }

    // ---------- Autorización por rol ----------

    @Test
    void unAdminPuedeEntrarEnLasRutasDeAdmin() throws Exception {
        String token = loginAndGetToken("admin@test.com", "password-de-admin-123");

        mockMvc.perform(get("/admin/members").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    @Test
    void unSocioNoPuedeEntrarEnLasRutasDeAdminYRecibe403() throws Exception {
        createUser("socio@test.com", "password-123", Role.MEMBER);
        String token = loginAndGetToken("socio@test.com", "password-123");

        mockMvc.perform(get("/admin/members").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    // ---------- Utilidades ----------

    private User createUser(String email, String rawPassword, Role role) {
        return userRepository.saveAndFlush(new User(email, passwordEncoder.encode(rawPassword), role));
    }

    private String loginJson(String email, String password) {
        return """
                {"email": "%s", "password": "%s"}
                """.formatted(email, password);
    }

    private String loginAndGetToken(String email, String password) throws Exception {
        String body = mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson(email, password)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.accessToken");
    }
}