package com.xivodev.pitufoscarbayu.membership;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDate;

@Entity
@Table(name = "memberships")
public class Membership {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "member_id", nullable = false, updatable = false)
    private Long memberId;

    @Column(name = "valid_from", nullable = false)
    private LocalDate validFrom;

    @Column(name = "valid_to", nullable = false)
    private LocalDate validTo;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_status", nullable = false, length = 20)
    private PaymentStatus paymentStatus;

    protected Membership() {
    }

    public Membership(Long memberId, LocalDate validFrom, LocalDate validTo, PaymentStatus paymentStatus) {
        this.memberId = memberId;
        this.validFrom = validFrom;
        this.validTo = validTo;
        this.paymentStatus = paymentStatus;
    }

    public Long getId() { return id; }
    public Long getMemberId() { return memberId; }
    public LocalDate getValidFrom() { return validFrom; }
    public LocalDate getValidTo() { return validTo; }
    public PaymentStatus getPaymentStatus() { return paymentStatus; }
}