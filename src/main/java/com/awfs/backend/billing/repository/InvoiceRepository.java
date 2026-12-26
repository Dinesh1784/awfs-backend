package com.awfs.backend.billing.repository;

import com.awfs.backend.billing.domain.Invoice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import com.awfs.backend.billing.domain.InvoiceStatus;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

public interface InvoiceRepository extends JpaRepository<Invoice, UUID>, JpaSpecificationExecutor<Invoice> {

    Optional<Invoice> findByInvoiceNo(String invoiceNo);

    @Query("select count(i) from Invoice i where i.status = :s and i.createdAt >= :from and i.createdAt < :to")
    long countCreated(@Param("s") InvoiceStatus s, @Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    @Query("select coalesce(sum(i.total), 0) from Invoice i where i.status = :s and i.createdAt >= :from and i.createdAt < :to")
    BigDecimal sumBilled(@Param("s") InvoiceStatus s, @Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    @Query("select coalesce(sum(i.total), 0) from Invoice i where i.status = :s and i.paid = false and i.createdAt >= :from and i.createdAt < :to")
    BigDecimal sumPending(@Param("s") InvoiceStatus s, @Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    /** Cash basis: money received in the period, by payment date. */
    @Query("select coalesce(sum(i.total), 0) from Invoice i where i.status = :s and i.paid = true and i.paidOn >= :from and i.paidOn <= :to")
    BigDecimal sumCollected(@Param("s") InvoiceStatus s, @Param("from") LocalDate from, @Param("to") LocalDate to);

    @Query("select coalesce(sum(i.total), 0) from Invoice i where i.status = :s and i.paid = false")
    BigDecimal sumPendingAllTime(@Param("s") InvoiceStatus s);

    @Query("select count(i) from Invoice i where i.status = :s and i.paid = false")
    long countUnpaidAllTime(@Param("s") InvoiceStatus s);
}
