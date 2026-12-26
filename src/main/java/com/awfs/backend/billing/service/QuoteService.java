package com.awfs.backend.billing.service;

import com.awfs.backend.billing.domain.Coupon;
import com.awfs.backend.billing.domain.CouponScope;
import com.awfs.backend.billing.domain.MembershipStatus;
import com.awfs.backend.billing.dto.BillingDtos.QuoteLineResponse;
import com.awfs.backend.billing.dto.BillingDtos.QuoteResponse;
import com.awfs.backend.billing.dto.BillingDtos.SaleItem;
import com.awfs.backend.billing.dto.BillingDtos.SaleRequest;
import com.awfs.backend.billing.repository.MembershipRepository;
import com.awfs.backend.common.exception.BadRequestException;
import com.awfs.backend.common.exception.ConflictException;
import com.awfs.backend.program.domain.MembershipPlan;
import com.awfs.backend.program.domain.Program;
import com.awfs.backend.program.repository.MembershipPlanRepository;
import com.awfs.backend.user.domain.Role;
import com.awfs.backend.user.domain.User;
import com.awfs.backend.user.domain.UserStatus;
import com.awfs.backend.user.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Works out a sale without saving it. Calculation order:
 * line amount − line coupon = line total → subtotal = Σ line totals → − invoice coupon → − manual discount = total.
 * Each step floors at 0.
 */
@Service
@RequiredArgsConstructor
public class QuoteService {

    private static final DateTimeFormatter D = DateTimeFormatter.ofPattern("dd-MMM-yyyy");

    private final UserService userService;
    private final MembershipPlanRepository planRepository;
    private final MembershipRepository membershipRepository;
    private final CouponService couponService;
    private final Clock clock;

    public record Line(MembershipPlan plan, LocalDate start, LocalDate end, User trainer, String description,
                       BigDecimal amount, Coupon coupon, BigDecimal discount, BigDecimal lineTotal) {
    }

    public record Quote(User member, List<Line> lines, BigDecimal subtotal, Coupon invoiceCoupon,
                        BigDecimal couponDiscount, BigDecimal manualDiscount, String manualDiscountReason,
                        BigDecimal total) {
    }

    @Transactional(readOnly = true)
    public QuoteResponse preview(SaleRequest req) {
        return toResponse(build(req));
    }

    /** Must run inside a transaction (lazy plan/program access). */
    public Quote build(SaleRequest req) {
        User member = userService.getByCode(req.memberCode());
        if (member.getRole() != Role.MEMBER) {
            throw new BadRequestException(member.getRole().display(member.getPersonCode()) + " is not a member");
        }
        if (member.getStatus() != UserStatus.ACTIVE) {
            throw new BadRequestException("Member " + member.getRole().display(member.getPersonCode()) + " is inactive");
        }
        LocalDate today = LocalDate.now(clock);
        Set<java.util.UUID> programs = new HashSet<>();
        Set<String> couponsUsed = new HashSet<>();
        List<Line> lines = new ArrayList<>();

        for (SaleItem item : req.items()) {
            MembershipPlan plan = planRepository.findById(item.planId())
                    .orElseThrow(() -> new BadRequestException("Plan not found: " + item.planId()));
            Program program = plan.getProgram();
            if (!plan.isActive() || !program.isActive()) {
                throw new BadRequestException(program.getName() + " " + plan.getDurationType() + " is not on sale");
            }
            if (!programs.add(program.getId())) {
                throw new BadRequestException(program.getName() + " appears more than once in this sale");
            }

            LocalDate start = item.startDate() != null ? item.startDate() : defaultStart(member, program, today);
            LocalDate end = start.plusMonths(plan.getDurationMonths()).minusDays(1);
            if (membershipRepository.overlaps(member.getId(), program.getId(), start, end, MembershipStatus.CANCELLED)) {
                throw new ConflictException(program.getName() + " already has a membership overlapping "
                        + start.format(D) + " to " + end.format(D));
            }

            User trainer = resolveTrainer(item.trainerCode(), program);
            BigDecimal amount = Money.of(plan.getPrice());
            Coupon coupon = null;
            BigDecimal discount = Money.of(BigDecimal.ZERO);
            if (notBlank(item.couponCode())) {
                coupon = couponService.validate(item.couponCode(), member, CouponScope.PROGRAM, program, amount);
                if (!couponsUsed.add(coupon.getCode())) {
                    throw new BadRequestException("Coupon " + coupon.getCode() + " can be used only once per member");
                }
                discount = CouponService.discount(coupon, amount);
            }
            String desc = program.getName() + " – " + label(plan) + " (" + start.format(D) + " to " + end.format(D) + ")";
            lines.add(new Line(plan, start, end, trainer, desc.length() > 150 ? desc.substring(0, 150) : desc,
                    amount, coupon, discount, Money.floorZero(amount.subtract(discount))));
        }

        BigDecimal subtotal = Money.of(lines.stream().map(Line::lineTotal).reduce(BigDecimal.ZERO, BigDecimal::add));

        Coupon invoiceCoupon = null;
        BigDecimal couponDiscount = Money.of(BigDecimal.ZERO);
        if (notBlank(req.invoiceCouponCode())) {
            invoiceCoupon = couponService.validate(req.invoiceCouponCode(), member, CouponScope.INVOICE, null, subtotal);
            couponDiscount = CouponService.discount(invoiceCoupon, subtotal);
        }
        BigDecimal afterCoupon = Money.floorZero(subtotal.subtract(couponDiscount));

        BigDecimal manual = Money.of(req.manualDiscount());
        String reason = notBlank(req.manualDiscountReason()) ? req.manualDiscountReason().trim() : null;
        if (manual.signum() > 0 && reason == null) {
            throw new BadRequestException("A reason is required for a staff discount");
        }
        manual = Money.min(manual, afterCoupon);
        if (manual.signum() == 0) {
            reason = null;
        }
        BigDecimal total = Money.floorZero(afterCoupon.subtract(manual));
        return new Quote(member, lines, subtotal, invoiceCoupon, couponDiscount, manual, reason, total);
    }

    /** Day after the latest current/future membership in this program; today if none. */
    private LocalDate defaultStart(User member, Program program, LocalDate today) {
        LocalDate latest = membershipRepository.latestEnd(member.getId(), program.getId(), MembershipStatus.CANCELLED);
        return latest != null && !latest.isBefore(today) ? latest.plusDays(1) : today;
    }

    private User resolveTrainer(String code, Program program) {
        if (!notBlank(code)) {
            if (program.isRequiresTrainer()) {
                throw new BadRequestException(program.getName() + " needs a trainer");
            }
            return null;
        }
        User t = userService.getByCode(code);
        if (t.getRole() != Role.TRAINER) {
            throw new BadRequestException(t.getRole().display(t.getPersonCode()) + " is not a trainer");
        }
        if (t.getStatus() != UserStatus.ACTIVE) {
            throw new BadRequestException("Trainer " + t.getRole().display(t.getPersonCode()) + " is inactive");
        }
        return t;
    }

    static String label(MembershipPlan plan) {
        return switch (plan.getDurationType()) {
            case MONTHLY -> "Monthly";
            case QUARTERLY -> "Quarterly";
            case HALF_YEARLY -> "Half-yearly";
            case ANNUAL -> "Annual";
        };
    }

    private static boolean notBlank(String s) {
        return s != null && !s.isBlank();
    }

    static QuoteResponse toResponse(Quote q) {
        return new QuoteResponse(q.member().getPersonCode(),
                q.lines().stream().map(l -> new QuoteLineResponse(l.plan().getId(), l.plan().getProgram().getName(),
                        l.plan().getProgram().getColor(), l.plan().getDurationType(), l.start(), l.end(),
                        l.trainer() == null ? null : l.trainer().getPersonCode(), l.description(), l.amount(),
                        l.coupon() == null ? null : l.coupon().getCode(), l.discount(), l.lineTotal())).toList(),
                q.subtotal(), q.invoiceCoupon() == null ? null : q.invoiceCoupon().getCode(),
                q.couponDiscount(), q.manualDiscount(), q.total());
    }
}
