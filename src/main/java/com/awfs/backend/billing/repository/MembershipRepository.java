package com.awfs.backend.billing.repository;

import com.awfs.backend.billing.domain.Membership;
import com.awfs.backend.billing.domain.MembershipStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.UUID;

public interface MembershipRepository extends JpaRepository<Membership, UUID> {

    /** Latest end date of the member's non-cancelled memberships in a program (null if none). */
    @Query("""
            select max(m.endDate) from Membership m
            where m.member.id = :memberId and m.plan.program.id = :programId and m.status <> :cancelled
            """)
    LocalDate latestEnd(@Param("memberId") UUID memberId, @Param("programId") UUID programId,
                        @Param("cancelled") MembershipStatus cancelled);

    @Query("""
            select count(m) > 0 from Membership m
            where m.member.id = :memberId and m.plan.program.id = :programId and m.status <> :cancelled
              and m.startDate <= :end and m.endDate >= :start
            """)
    boolean overlaps(@Param("memberId") UUID memberId, @Param("programId") UUID programId,
                     @Param("start") LocalDate start, @Param("end") LocalDate end,
                     @Param("cancelled") MembershipStatus cancelled);

    @Modifying
    @Query("update Membership m set m.status = :expired where m.status = :active and m.endDate < :today")
    int expire(@Param("today") LocalDate today, @Param("active") MembershipStatus active,
               @Param("expired") MembershipStatus expired);
}
