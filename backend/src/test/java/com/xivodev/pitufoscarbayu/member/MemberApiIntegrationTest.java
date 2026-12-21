package com.xivodev.pitufoscarbayu.member;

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
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mysql.MySQLContainer;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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
class MemberApiIntegrationTest {

    @Container
    @ServiceConnection
    static MySQLContainer mysql = new MySQLContainer("mysql:8.4");

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void crearSocioDevuelve201ConIdPublicoYEstadoActivo() throws Exception {
        String token = adminToken();

        mockMvc.perform(post("/admin/members")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(memberJson("0001", "Ana", "García")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.publicId").isNotEmpty())
                .andExpect(jsonPath("$.memberNumber").value("0001"))
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    void numeroDeSocioDuplicadoDevuelve409() throws Exception {
        String token = adminToken();
        createMember(token, "0001", "Ana", "García");

        mockMvc.perform(post("/admin/members")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(memberJson("0001", "Luis", "Pérez")))
                .andExpect(status().isConflict());
    }

    @Test
    void datosInvalidosDevuelven400ConElDetalleDeCadaCampo() throws Exception {
        String token = adminToken();

        mockMvc.perform(post("/admin/members")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(memberJson("0001", "", "García")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.firstName").exists());
    }

    @Test
    void consultarUnSocioInexistenteDevuelve404() throws Exception {
        mockMvc.perform(get("/admin/members/999999")
                        .header("Authorization", "Bearer " + adminToken()))
                .andExpect(status().isNotFound());
    }

    @Test
    void actualizarUnSocioCambiaSusDatosYSuEstado() throws Exception {
        String token = adminToken();
        int id = createMember(token, "0001", "Ana", "García");

        mockMvc.perform(put("/admin/members/" + id)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"firstName": "Ana María", "lastName": "García", "status": "SUSPENDED"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value("Ana María"))
                .andExpect(jsonPath("$.status").value("SUSPENDED"))
                .andExpect(jsonPath("$.memberNumber").value("0001"));
    }

    @Test
    void laBusquedaFiltraPorNombreYPagina() throws Exception {
        String token = adminToken();
        createMember(token, "0001", "Ana", "García");
        createMember(token, "0002", "Luis", "Pérez");

        mockMvc.perform(get("/admin/members").param("q", "ana")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].firstName").value("Ana"));
    }

    @Test
    void unSocioNoPuedeGestionarSocios() throws Exception {
        userRepository.saveAndFlush(new User("socio@test.com", passwordEncoder.encode("password-123"), Role.MEMBER));
        String token = login("socio@test.com", "password-123");

        mockMvc.perform(get("/admin/members").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    @Test
    void sinTokenNoSePuedeAccederALaListaDeSocios() throws Exception {
        mockMvc.perform(get("/admin/members"))
                .andExpect(status().isUnauthorized());
    }

    // ---------- Utilidades ----------

    private String memberJson(String number, String firstName, String lastName) {
        return """
                {"memberNumber": "%s", "firstName": "%s", "lastName": "%s", "birthDate": "1990-05-12"}
                """.formatted(number, firstName, lastName);
    }

    private int createMember(String token, String number, String firstName, String lastName) throws Exception {
        String body = mockMvc.perform(post("/admin/members")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(memberJson(number, firstName, lastName)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.id");
    }

    private String adminToken() throws Exception {
        return login("admin@test.com", "password-de-admin-123");
    }

    private String login(String email, String password) throws Exception {
        String body = mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "%s", "password": "%s"}
                                """.formatted(email, password)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.accessToken");
    }
}