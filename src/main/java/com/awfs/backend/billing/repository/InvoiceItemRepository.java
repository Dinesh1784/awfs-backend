package com.awfs.backend.billing.repository;

import com.awfs.backend.billing.domain.InvoiceItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.UUID;

public interface InvoiceItemRepository extends JpaRepository<InvoiceItem, UUID> {

    /** All memberships of a member (each has exactly one invoice line), newest period first. */
    @Query("""
            select ii from InvoiceItem ii
              join fetch ii.membership m join fetch m.plan p join fetch p.program
              join fetch ii.invoice
              left join fetch m.trainer
            where m.member.id = :memberId
            order by m.startDate desc, m.createdAt desc
            """)
    List<InvoiceItem> findMembershipsOf(@Param("memberId") UUID memberId);

    /** Paged history, newest period first. */
    @Query(value = """
            select ii from InvoiceItem ii
              join fetch ii.membership m join fetch m.plan p join fetch p.program
              join fetch ii.invoice
              left join fetch m.trainer
            where m.member.id = :memberId
            """,
            countQuery = "select count(ii) from InvoiceItem ii where ii.membership.member.id = :memberId")
    Page<InvoiceItem> pageMembershipsOf(@Param("memberId") UUID memberId, Pageable pageable);

    /** Current or upcoming (not cancelled, not ended), soonest end first. */
    @Query("""
            select ii from InvoiceItem ii
              join fetch ii.membership m join fetch m.plan p join fetch p.program
              join fetch ii.invoice
              left join fetch m.trainer
            where m.member.id = :memberId and m.status <> com.awfs.backend.billing.domain.MembershipStatus.CANCELLED
              and m.endDate >= :today
            order by m.startDate asc
            """)
    List<InvoiceItem> currentOf(@Param("memberId") UUID memberId, @Param("today") java.time.LocalDate today);

    /** Ended or cancelled, most recent first. */
    @Query(value = """
            select ii from InvoiceItem ii
              join fetch ii.membership m join fetch m.plan p join fetch p.program
              join fetch ii.invoice
              left join fetch m.trainer
            where m.member.id = :memberId
              and (m.status = com.awfs.backend.billing.domain.MembershipStatus.CANCELLED or m.endDate < :today)
            order by m.endDate desc, m.createdAt desc
            """)
    List<InvoiceItem> pastOf(@Param("memberId") UUID memberId, @Param("today") java.time.LocalDate today, Pageable limit);

    long countByMembershipMemberId(UUID memberId);
}
