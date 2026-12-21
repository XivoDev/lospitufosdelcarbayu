package com.xivodev.pitufoscarbayu.member;

import java.time.LocalDate;
import java.util.UUID;

public record MemberResponse(
        Long id,
        UUID publicId,
        String memberNumber,
        String firstName,
        String lastName,
        String phone,
        LocalDate birthDate,
        MemberStatus status,
        LocalDate joinedAt) {

    public static MemberResponse from(Member member) {
        return new MemberResponse(
                member.getId(),
                member.getPublicId(),
                member.getMemberNumber(),
                member.getFirstName(),
                member.getLastName(),
                member.getPhone(),
                member.getBirthDate(),
                member.getStatus(),
                member.getJoinedAt());
    }
}