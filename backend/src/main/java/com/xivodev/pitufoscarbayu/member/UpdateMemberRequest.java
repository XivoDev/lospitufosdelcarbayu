package com.xivodev.pitufoscarbayu.member;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record UpdateMemberRequest(
        @NotBlank @Size(max = 100) String firstName,
        @NotBlank @Size(max = 150) String lastName,
        @Size(max = 30) String phone,
        @Past LocalDate birthDate,
        @NotNull MemberStatus status) {
}