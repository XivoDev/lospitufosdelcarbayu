package com.xivodev.pitufoscarbayu.membership;

import java.time.LocalDate;

public record MembershipResponse(
        Long id,
        Long memberId,
        LocalDate validFrom,
        LocalDate validTo,
        PaymentStatus paymentStatus) {

    public static MembershipResponse from(Membership membership) {
        return new MembershipResponse(
                membership.getId(),
                membership.getMemberId(),
                membership.getValidFrom(),
                membership.getValidTo(),
                membership.getPaymentStatus());
    }
}