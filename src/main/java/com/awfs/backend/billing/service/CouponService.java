package com.awfs.backend.billing.service;

import com.awfs.backend.billing.domain.Coupon;
import com.awfs.backend.billing.domain.CouponScope;
import com.awfs.backend.billing.domain.DiscountType;
import com.awfs.backend.billing.domain.RedemptionStatus;
import com.awfs.backend.billing.dto.BillingDtos.CouponRequest;
import com.awfs.backend.billing.dto.BillingDtos.CouponResponse;
import com.awfs.backend.billing.repository.CouponRedemptionRepository;
import com.awfs.backend.billing.repository.CouponRepository;
import com.awfs.backend.common.exception.BadRequestException;
import com.awfs.backend.common.exception.ConflictException;
import com.awfs.backend.common.exception.NotFoundException;
import com.awfs.backend.program.domain.Program;
import com.awfs.backend.program.repository.ProgramRepository;
import com.awfs.backend.user.domain.User;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class CouponService {

    private final CouponRepository couponRepository;
    private final CouponRedemptionRepository redemptionRepository;
    private final ProgramRepository programRepository;
    private final Clock clock;

    @Transactional(readOnly = true)
    public List<CouponResponse> list(Boolean active) {
        List<Coupon> list = active == null ? couponRepository.findAllByOrderByCreatedAtDesc()
                : couponRepository.findByActiveOrderByCreatedAtDesc(active);
        return list.stream().map(CouponService::toResponse).toList();
    }

    @Transactional
    public CouponResponse create(CouponRequest req) {
        String code = normalize(req.code());
        if (couponRepository.existsByCode(code)) {
            throw new ConflictException("Coupon already exists: " + code);
        }
        Coupon c = new Coupon();
        c.setCode(code);
        apply(c, req);
        c.setActive(true);
        return toResponse(couponRepository.save(c));
    }

    /** Everything except the code can be edited. */
    @Transactional
    public CouponResponse update(String code, CouponRequest req) {
        Coupon c = getByCode(code);
        apply(c, req);
        if (c.getUsageLimit() != null && c.getUsageLimit() < c.getUsedCount()) {
            throw new BadRequestException("Usage limit cannot be below times already used (" + c.getUsedCount() + ")");
        }
        return toResponse(c);
    }

    @Transactional
    public CouponResponse setActive(String code, boolean active) {
        Coupon c = getByCode(code);
        c.setActive(active);
        return toResponse(c);
    }

    public Coupon getByCode(String code) {
        return couponRepository.findByCode(normalize(code))
                .orElseThrow(() -> new NotFoundException("Coupon not found: " + code));
    }

    /**
     * Checks that the coupon can be used by this member on this line/invoice. Does not take a use.
     * @param program the line's program (PROGRAM scope) or null (INVOICE scope)
     */
    public Coupon validate(String rawCode, User member, CouponScope scope, Program program, BigDecimal amount) {
        Coupon c = couponRepository.findByCode(normalize(rawCode))
                .orElseThrow(() -> new BadRequestException("Coupon not found: " + rawCode));
        String code = c.getCode();
        LocalDate today = LocalDate.now(clock);
        if (!c.isActive()) {
            throw new BadRequestException("Coupon " + code + " is not active");
        }
        if (today.isBefore(c.getValidFrom()) || (c.getValidTo() != null && today.isAfter(c.getValidTo()))) {
            throw new BadRequestException("Coupon " + code + " is not valid today");
        }
        if (c.getScope() != scope) {
            throw new BadRequestException(scope == CouponScope.INVOICE
                    ? "Coupon " + code + " applies to a program, not the whole invoice"
                    : "Coupon " + code + " applies to the whole invoice, not a single program");
        }
        if (c.getProgram() != null && (program == null || !c.getProgram().getId().equals(program.getId()))) {
            throw new BadRequestException("Coupon " + code + " is only for " + c.getProgram().getName());
        }
        if (c.getMinAmount() != null && amount.compareTo(c.getMinAmount()) < 0) {
            throw new BadRequestException("Coupon " + code + " needs a minimum amount of " + c.getMinAmount());
        }
        if (c.getUsageLimit() != null && c.getUsedCount() >= c.getUsageLimit()) {
            throw new BadRequestException("Coupon " + code + " has reached its usage limit");
        }
        if (redemptionRepository.existsByCouponIdAndMemberIdAndStatus(c.getId(), member.getId(), RedemptionStatus.ACTIVE)) {
            throw new BadRequestException("This member has already used coupon " + code);
        }
        return c;
    }

    /** Discount for an amount; never more than the amount. */
    public static BigDecimal discount(Coupon c, BigDecimal amount) {
        BigDecimal d = c.getDiscountType() == DiscountType.PERCENT
                ? amount.multiply(c.getDiscountValue()).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP)
                : Money.of(c.getDiscountValue());
        if (c.getMaxDiscount() != null) {
            d = Money.min(d, c.getMaxDiscount());
        }
        return Money.of(Money.min(d, amount));
    }

    private void apply(Coupon c, CouponRequest req) {
        if (req.discountType() == DiscountType.PERCENT && req.discountValue().compareTo(BigDecimal.valueOf(100)) > 0) {
            throw new BadRequestException("Percentage cannot be more than 100");
        }
        if (req.validTo() != null && req.validTo().isBefore(req.validFrom())) {
            throw new BadRequestException("Valid-to date must be on or after valid-from");
        }
        if (req.scope() == CouponScope.INVOICE && req.programId() != null) {
            throw new BadRequestException("An invoice coupon cannot be limited to a program");
        }
        c.setDescription(req.description() == null || req.description().isBlank() ? null : req.description().trim());
        c.setScope(req.scope());
        c.setProgram(req.programId() == null ? null : programRepository.findById(req.programId())
                .orElseThrow(() -> new BadRequestException("Program not found: " + req.programId())));
        c.setDiscountType(req.discountType());
        c.setDiscountValue(Money.of(req.discountValue()));
        c.setMaxDiscount(req.discountType() == DiscountType.PERCENT && req.maxDiscount() != null ? Money.of(req.maxDiscount()) : null);
        c.setMinAmount(req.minAmount() == null ? null : Money.of(req.minAmount()));
        c.setValidFrom(req.validFrom());
        c.setValidTo(req.validTo());
        c.setUsageLimit(req.usageLimit());
    }

    static String normalize(String code) {
        return code == null ? "" : code.trim().toUpperCase(Locale.ROOT);
    }

    static CouponResponse toResponse(Coupon c) {
        return new CouponResponse(c.getCode(), c.getDescription(), c.getScope(),
                c.getProgram() == null ? null : c.getProgram().getId(),
                c.getProgram() == null ? null : c.getProgram().getName(),
                c.getDiscountType(), c.getDiscountValue(), c.getMaxDiscount(), c.getMinAmount(),
                c.getValidFrom(), c.getValidTo(), c.getUsageLimit(), c.getUsedCount(), c.isActive());
    }
}
