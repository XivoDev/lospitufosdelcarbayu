package com.xivodev.pitufoscarbayu.membership;

import com.xivodev.pitufoscarbayu.member.Member;
import com.xivodev.pitufoscarbayu.member.MemberRepository;
import com.xivodev.pitufoscarbayu.member.MemberStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mysql.MySQLContainer;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = {
        "app.jwt.secret=clave-de-pruebas-con-mas-de-treinta-y-dos-caracteres",
        "app.jwt.expiration-minutes=15",
        "app.admin.email=admin@test.com",
        "app.admin.password=password-de-admin-123"
})
@Testcontainers
@Transactional
class MembershipServiceIntegrationTest {

    @Container
    @ServiceConnection
    static MySQLContainer mysql = new MySQLContainer("mysql:8.4");

    @Autowired
    private MemberRepository memberRepository;
    @Autowired
    private MembershipRepository membershipRepository;
    @Autowired
    private MembershipService membershipService;

    // Fecha fija para que los tests no dependan del día en que se ejecuten
    private static final LocalDate HOY = LocalDate.of(2026, 6, 15);

    @Test
    void socioConCuotaPagadaYVigenteEstaActivo() {
        Member member = createMember();
        addMembership(member, LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31), PaymentStatus.PAID);

        assertThat(membershipService.isMemberActive(member.getId(), HOY)).isTrue();
    }

    @Test
    void socioSinCuotasNoEstaActivo() {
        Member member = createMember();

        assertThat(membershipService.isMemberActive(member.getId(), HOY)).isFalse();
    }

    @Test
    void socioConCuotaCaducadaNoEstaActivo() {
        Member member = createMember();
        addMembership(member, LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31), PaymentStatus.PAID);

        assertThat(membershipService.isMemberActive(member.getId(), HOY)).isFalse();
    }

    @Test
    void socioConCuotaPendienteDePagoNoEstaActivo() {
        Member member = createMember();
        addMembership(member, LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31), PaymentStatus.PENDING);

        assertThat(membershipService.isMemberActive(member.getId(), HOY)).isFalse();
    }

    @Test
    void socioConCuotaQueTodaviaNoHaEmpezadoNoEstaActivo() {
        Member member = createMember();
        addMembership(member, LocalDate.of(2026, 7, 1), LocalDate.of(2027, 6, 30), PaymentStatus.PAID);

        assertThat(membershipService.isMemberActive(member.getId(), HOY)).isFalse();
    }

    @Test
    void elUltimoDiaDeLaCuotaTodaviaCuentaComoActivo() {
        Member member = createMember();
        addMembership(member, LocalDate.of(2026, 1, 1), HOY, PaymentStatus.PAID);

        assertThat(membershipService.isMemberActive(member.getId(), HOY)).isTrue();
    }

    @Test
    void socioSuspendidoNoEstaActivoAunqueTengaCuotaVigente() {
        Member member = createMember();
        addMembership(member, LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31), PaymentStatus.PAID);
        member.setStatus(MemberStatus.SUSPENDED);
        memberRepository.saveAndFlush(member);

        assertThat(membershipService.isMemberActive(member.getId(), HOY)).isFalse();
    }

    private Member createMember() {
        return memberRepository.saveAndFlush(new Member("0001", "Ana", "García", null, null, HOY));
    }

    private void addMembership(Member member, LocalDate from, LocalDate to, PaymentStatus status) {
        membershipRepository.saveAndFlush(new Membership(member.getId(), from, to, status));
    }
}