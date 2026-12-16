package com.xivodev.pitufoscarbayu.user;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.dao.DataIntegrityViolationException;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mysql.MySQLContainer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers
class UserRepositoryTest {

    @Container
    @ServiceConnection
    static MySQLContainer mysql = new MySQLContainer("mysql:8.4");

    @Autowired
    private UserRepository userRepository;

    @Test
    void guardaUnUsuarioYLoRecuperaPorEmail() {
        userRepository.save(new User("ana@ejemplo.com", "hash-de-prueba", Role.MEMBER));

        var encontrado = userRepository.findByEmail("ana@ejemplo.com");

        assertThat(encontrado).isPresent();
        assertThat(encontrado.get().getId()).isNotNull();
        assertThat(encontrado.get().getRole()).isEqualTo(Role.MEMBER);
        assertThat(encontrado.get().isEnabled()).isTrue();
        assertThat(encontrado.get().getCreatedAt()).isNotNull();
    }

    @Test
    void existsByEmailDistingueEntreExistenteYNoExistente() {
        userRepository.save(new User("luis@ejemplo.com", "hash-de-prueba", Role.PARTNER));

        assertThat(userRepository.existsByEmail("luis@ejemplo.com")).isTrue();
        assertThat(userRepository.existsByEmail("nadie@ejemplo.com")).isFalse();
    }

    @Test
    void noPermiteDosUsuariosConElMismoEmail() {
        userRepository.saveAndFlush(new User("repetido@ejemplo.com", "hash-1", Role.MEMBER));

        assertThatThrownBy(() ->
                userRepository.saveAndFlush(new User("repetido@ejemplo.com", "hash-2", Role.MEMBER)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}