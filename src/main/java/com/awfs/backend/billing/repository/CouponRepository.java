package com.awfs.backend.billing.repository;

import com.awfs.backend.billing.domain.Coupon;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CouponRepository extends JpaRepository<Coupon, UUID> {

    Optional<Coupon> findByCode(String code);

    boolean existsByCode(String code);

    List<Coupon> findAllByOrderByCreatedAtDesc();

    List<Coupon> findByActiveOrderByCreatedAtDesc(boolean active);

    /** Atomically takes one use; returns 0 when the usage limit is already reached. */
    @Modifying(flushAutomatically = true)
    @Query("update Coupon c set c.usedCount = c.usedCount + 1 where c.id = :id and (c.usageLimit is null or c.usedCount < c.usageLimit)")
    int takeUse(@Param("id") UUID id);

    @Modifying(flushAutomatically = true)
    @Query("update Coupon c set c.usedCount = c.usedCount - 1 where c.id = :id and c.usedCount > 0")
    int releaseUse(@Param("id") UUID id);
}
