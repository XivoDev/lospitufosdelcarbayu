package com.xivodev.pitufoscarbayu.member;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MemberRepository extends JpaRepository<Member, Long> {

    boolean existsByMemberNumber(String memberNumber);

    @Query("""
            select m from Member m
            where lower(m.firstName) like lower(concat('%', :q, '%'))
               or lower(m.lastName) like lower(concat('%', :q, '%'))
               or lower(m.memberNumber) like lower(concat('%', :q, '%'))
            """)
    Page<Member> search(@Param("q") String q, Pageable pageable);
}