package com.xivodev.pitufoscarbayu.membership;

import com.xivodev.pitufoscarbayu.common.BadRequestException;
import com.xivodev.pitufoscarbayu.common.ResourceNotFoundException;
import com.xivodev.pitufoscarbayu.member.Member;
import com.xivodev.pitufoscarbayu.member.MemberRepository;
import com.xivodev.pitufoscarbayu.member.MemberStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class MembershipService {

    private final MembershipRepository membershipRepository;
    private final MemberRepository memberRepository;

    public MembershipService(MembershipRepository membershipRepository, MemberRepository memberRepository) {
        this.membershipRepository = membershipRepository;
        this.memberRepository = memberRepository;
    }

    @Transactional
    public MembershipResponse create(Long memberId, CreateMembershipRequest request) {
        checkMemberExists(memberId);
        if (request.validTo().isBefore(request.validFrom())) {
            throw new BadRequestException("La fecha de fin no puede ser anterior a la de inicio");
        }
        Membership membership = new Membership(
                memberId, request.validFrom(), request.validTo(), request.paymentStatus());
        return MembershipResponse.from(membershipRepository.save(membership));
    }

    public List<MembershipResponse> list(Long memberId) {
        checkMemberExists(memberId);
        return membershipRepository.findByMemberIdOrderByValidFromDesc(memberId)
                .stream()
                .map(MembershipResponse::from)
                .toList();
    }

    // La regla de "socio activo": estado ACTIVE y una cuota pagada que incluya la fecha dada.
    public boolean isMemberActive(Long memberId, LocalDate today) {
        Member member = memberRepository.findById(memberId)
                .orElseThrow(() -> new ResourceNotFoundException("Socio no encontrado: " + memberId));
        if (member.getStatus() != MemberStatus.ACTIVE) {
            return false;
        }
        return membershipRepository.countValidOn(memberId, today) > 0;
    }

    private void checkMemberExists(Long memberId) {
        if (!memberRepository.existsById(memberId)) {
            throw new ResourceNotFoundException("Socio no encontrado: " + memberId);
        }
    }
}