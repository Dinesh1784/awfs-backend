package com.awfs.backend.billing.repository;

import com.awfs.backend.billing.domain.CouponRedemption;
import com.awfs.backend.billing.domain.RedemptionStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface CouponRedemptionRepository extends JpaRepository<CouponRedemption, UUID> {

    boolean existsByCouponIdAndMemberIdAndStatus(UUID couponId, UUID memberId, RedemptionStatus status);

    List<CouponRedemption> findByInvoiceIdAndStatus(UUID invoiceId, RedemptionStatus status);
}
