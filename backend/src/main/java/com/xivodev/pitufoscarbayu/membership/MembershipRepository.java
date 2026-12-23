package com.xivodev.pitufoscarbayu.membership;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface MembershipRepository extends JpaRepository<Membership, Long> {

    List<Membership> findByMemberIdOrderByValidFromDesc(Long memberId);

    @Query("""
            select count(ms) from Membership ms
            where ms.memberId = :memberId
              and ms.paymentStatus = com.xivodev.pitufoscarbayu.membership.PaymentStatus.PAID
              and ms.validFrom <= :date
              and ms.validTo >= :date
            """)
    long countValidOn(@Param("memberId") Long memberId, @Param("date") LocalDate date);
}