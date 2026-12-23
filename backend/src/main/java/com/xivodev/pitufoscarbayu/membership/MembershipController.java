package com.xivodev.pitufoscarbayu.membership;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/admin/members/{memberId}")
public class MembershipController {

    private final MembershipService membershipService;

    public MembershipController(MembershipService membershipService) {
        this.membershipService = membershipService;
    }

    @PostMapping("/memberships")
    @ResponseStatus(HttpStatus.CREATED)
    public MembershipResponse create(@PathVariable Long memberId,
                                     @Valid @RequestBody CreateMembershipRequest request) {
        return membershipService.create(memberId, request);
    }

    @GetMapping("/memberships")
    public List<MembershipResponse> list(@PathVariable Long memberId) {
        return membershipService.list(memberId);
    }

    @GetMapping("/active")
    public Map<String, Boolean> isActive(@PathVariable Long memberId) {
        LocalDate today = LocalDate.now(ZoneId.of("Europe/Madrid"));
        return Map.of("active", membershipService.isMemberActive(memberId, today));
    }
}