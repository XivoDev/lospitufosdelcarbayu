package com.xivodev.pitufoscarbayu.membership;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record CreateMembershipRequest(
        @NotNull LocalDate validFrom,
        @NotNull LocalDate validTo,
        @NotNull PaymentStatus paymentStatus) {
}