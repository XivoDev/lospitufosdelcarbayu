package com.xivodev.pitufoscarbayu.member;

import com.xivodev.pitufoscarbayu.common.ConflictException;
import com.xivodev.pitufoscarbayu.common.ResourceNotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Service
@Transactional(readOnly = true)
public class MemberService {

    private final MemberRepository memberRepository;

    public MemberService(MemberRepository memberRepository) {
        this.memberRepository = memberRepository;
    }

    public Page<MemberResponse> list(String query, Pageable pageable) {
        Page<Member> page = (query == null || query.isBlank())
                ? memberRepository.findAll(pageable)
                : memberRepository.search(query.trim(), pageable);
        return page.map(MemberResponse::from);
    }

    public MemberResponse get(Long id) {
        return MemberResponse.from(findOrThrow(id));
    }

    @Transactional
    public MemberResponse create(CreateMemberRequest request) {
        String number = request.memberNumber().trim();
        if (memberRepository.existsByMemberNumber(number)) {
            throw new ConflictException("Ya existe un socio con el número " + number);
        }
        Member member = new Member(
                number,
                request.firstName().trim(),
                request.lastName().trim(),
                blankToNull(request.phone()),
                request.birthDate(),
                request.joinedAt() != null ? request.joinedAt() : LocalDate.now());
        return MemberResponse.from(memberRepository.save(member));
    }

    @Transactional
    public MemberResponse update(Long id, UpdateMemberRequest request) {
        Member member = findOrThrow(id);
        member.setFirstName(request.firstName().trim());
        member.setLastName(request.lastName().trim());
        member.setPhone(blankToNull(request.phone()));
        member.setBirthDate(request.birthDate());
        member.setStatus(request.status());
        return MemberResponse.from(member);
    }

    private Member findOrThrow(Long id) {
        return memberRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Socio no encontrado: " + id));
    }

    private static String blankToNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}