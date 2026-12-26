package com.awfs.backend.billing.service;

import com.awfs.backend.billing.domain.Invoice;
import com.awfs.backend.billing.domain.InvoiceItem;
import com.awfs.backend.billing.domain.InvoiceStatus;
import com.awfs.backend.billing.domain.MembershipStatus;
import com.awfs.backend.billing.domain.RedemptionStatus;
import com.awfs.backend.billing.dto.BillingDtos.InvoiceResponse;
import com.awfs.backend.billing.dto.BillingDtos.InvoiceStatsResponse;
import com.awfs.backend.billing.dto.BillingDtos.MembershipResponse;
import com.awfs.backend.billing.dto.BillingDtos.PaymentRequest;
import com.awfs.backend.billing.repository.CouponRedemptionRepository;
import com.awfs.backend.billing.repository.CouponRepository;
import com.awfs.backend.billing.repository.InvoiceItemRepository;
import com.awfs.backend.billing.repository.InvoiceRepository;
import com.awfs.backend.common.exception.BadRequestException;
import com.awfs.backend.common.exception.NotFoundException;
import com.awfs.backend.user.domain.User;
import com.awfs.backend.user.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class InvoiceService {

    private final InvoiceRepository invoiceRepository;
    private final InvoiceItemRepository itemRepository;
    private final CouponRepository couponRepository;
    private final CouponRedemptionRepository redemptionRepository;
    private final UserService userService;
    private final Clock clock;

    @Transactional(readOnly = true)
    public Page<InvoiceResponse> list(String memberCode, Boolean paid, InvoiceStatus status, String q, Period period,
                                      int page, int size) {
        var pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100),
                Sort.by(Sort.Direction.DESC, "createdAt"));
        return invoiceRepository.findAll(spec(memberCode, paid, status, q, period), pageable).map(InvoiceMapper::toResponse);
    }

    /** All matching invoices (for CSV export), newest first. */
    @Transactional(readOnly = true)
    public List<InvoiceResponse> export(Boolean paid, InvoiceStatus status, String q, Period period) {
        return invoiceRepository.findAll(spec(null, paid, status, q, period), Sort.by(Sort.Direction.DESC, "createdAt"))
                .stream().map(InvoiceMapper::toResponse).toList();
    }

    private Specification<Invoice> spec(String memberCode, Boolean paid, InvoiceStatus status, String q, Period period) {
        Specification<Invoice> spec = (root, query, cb) -> cb.and(
                cb.greaterThanOrEqualTo(root.get("createdAt"), period.start()),
                cb.lessThan(root.get("createdAt"), period.endExclusive()));
        if (memberCode != null && !memberCode.isBlank()) {
            User m = userService.getByCode(memberCode);
            spec = spec.and((root, query, cb) -> cb.equal(root.get("member"), m));
        }
        if (paid != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("paid"), paid));
        }
        if (status != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("status"), status));
        }
        if (q != null && !q.isBlank()) {
            String term = "%" + q.trim().toLowerCase(Locale.ROOT) + "%";
            spec = spec.and((root, query, cb) -> {
                var member = root.join("member");
                return cb.or(cb.like(cb.lower(root.get("invoiceNo")), term),
                        cb.like(cb.lower(member.get("name")), term),
                        cb.like(cb.lower(member.get("personCode")), term),
                        cb.like(member.get("mobile"), term));
            });
        }
        return spec;
    }

    @Transactional(readOnly = true)
    public InvoiceResponse get(String invoiceNo) {
        return InvoiceMapper.toResponse(getEntity(invoiceNo));
    }

    @Transactional(readOnly = true)
    public InvoiceStatsResponse stats(Period p) {
        var s = InvoiceStatus.ACTIVE;
        return new InvoiceStatsResponse(p.from(), p.to(),
                invoiceRepository.countCreated(s, p.start(), p.endExclusive()),
                invoiceRepository.sumBilled(s, p.start(), p.endExclusive()),
                invoiceRepository.sumCollected(s, p.from(), p.to()),
                invoiceRepository.sumPending(s, p.start(), p.endExclusive()),
                invoiceRepository.sumPendingAllTime(s),
                invoiceRepository.countUnpaidAllTime(s));
    }

    /** Billed (by invoice date) and collected (by payment date) for each month of a year. */
    @Transactional(readOnly = true)
    public List<com.awfs.backend.billing.dto.BillingDtos.MonthTotal> monthly(int year) {
        var s = InvoiceStatus.ACTIVE;
        return java.util.stream.IntStream.rangeClosed(1, 12).mapToObj(m -> {
            LocalDate f = LocalDate.of(year, m, 1);
            LocalDate t = f.withDayOfMonth(f.lengthOfMonth());
            Period p = new Period(f, t);
            return new com.awfs.backend.billing.dto.BillingDtos.MonthTotal(m,
                    invoiceRepository.sumBilled(s, p.start(), p.endExclusive()),
                    invoiceRepository.sumCollected(s, f, t));
        }).toList();
    }

    @Transactional
    public InvoiceResponse updatePayment(String invoiceNo, PaymentRequest req) {
        Invoice inv = getEntity(invoiceNo);
        if (inv.getStatus() == InvoiceStatus.CANCELLED) {
            throw new BadRequestException("Invoice " + invoiceNo + " is cancelled");
        }
        if (req.paid()) {
            if (req.paymentMode() == null) {
                throw new BadRequestException("Payment mode is required when marked as paid");
            }
            inv.setPaid(true);
            inv.setPaymentMode(req.paymentMode());
            inv.setPaidOn(req.paidOn() != null ? req.paidOn() : LocalDate.now(clock));
        } else {
            inv.setPaid(false);
            inv.setPaymentMode(null);
            inv.setPaidOn(null);
        }
        inv.setPaymentNote(req.paymentNote() == null || req.paymentNote().isBlank() ? null : req.paymentNote().trim());
        return InvoiceMapper.toResponse(inv);
    }

    /** Cancels the invoice and its memberships; coupon uses are given back (member can use them again). */
    @Transactional
    public InvoiceResponse cancel(String invoiceNo) {
        Invoice inv = getEntity(invoiceNo);
        if (inv.getStatus() == InvoiceStatus.CANCELLED) {
            throw new BadRequestException("Invoice " + invoiceNo + " is already cancelled");
        }
        inv.setStatus(InvoiceStatus.CANCELLED);
        for (InvoiceItem it : inv.getItems()) {
            it.getMembership().setStatus(MembershipStatus.CANCELLED);
        }
        redemptionRepository.findByInvoiceIdAndStatus(inv.getId(), RedemptionStatus.ACTIVE).forEach(r -> {
            r.setStatus(RedemptionStatus.CANCELLED);
            couponRepository.releaseUse(r.getCoupon().getId());
        });
        return InvoiceMapper.toResponse(inv);
    }

    @Transactional(readOnly = true)
    public Page<MembershipResponse> memberships(String memberCode, int page, int size) {
        User m = userService.getByCode(memberCode);
        LocalDate today = LocalDate.now(clock);
        var pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100),
                Sort.by(Sort.Order.desc("membership.startDate"), Sort.Order.desc("membership.createdAt")));
        return itemRepository.pageMembershipsOf(m.getId(), pageable).map(it -> toMembership(it, today));
    }

    @Transactional(readOnly = true)
    public com.awfs.backend.billing.dto.BillingDtos.MembershipSummary membershipSummary(String memberCode, int recent) {
        User m = userService.getByCode(memberCode);
        LocalDate today = LocalDate.now(clock);
        var current = itemRepository.currentOf(m.getId(), today).stream().map(it -> toMembership(it, today)).toList();
        var past = itemRepository.pastOf(m.getId(), today, PageRequest.of(0, Math.max(recent, 0) == 0 ? 1 : recent))
                .stream().limit(recent).map(it -> toMembership(it, today)).toList();
        return new com.awfs.backend.billing.dto.BillingDtos.MembershipSummary(current, past,
                itemRepository.countByMembershipMemberId(m.getId()));
    }

    private static MembershipResponse toMembership(InvoiceItem it, LocalDate today) {
        var ms = it.getMembership();
        String state = ms.getStatus() == MembershipStatus.ACTIVE && ms.getStartDate().isAfter(today)
                ? "UPCOMING"
                : ms.getStatus() == MembershipStatus.ACTIVE && ms.getEndDate().isBefore(today)
                ? "EXPIRED" : ms.getStatus().name();
        long daysLeft = "ACTIVE".equals(state) ? ChronoUnit.DAYS.between(today, ms.getEndDate()) + 1 : 0;
        var t = ms.getTrainer();
        return new MembershipResponse(ms.getId(), ms.getPlan().getProgram().getName(),
                ms.getPlan().getProgram().getColor(), ms.getPlan().getDurationType(), ms.getStartDate(),
                ms.getEndDate(), ms.getPrice(), state, t == null ? null : t.getPersonCode(),
                t == null ? null : t.getName(), it.getInvoice().getInvoiceNo(), it.getInvoice().isPaid(), daysLeft);
    }

    private Invoice getEntity(String invoiceNo) {
        return invoiceRepository.findByInvoiceNo(invoiceNo.trim().toUpperCase(Locale.ROOT))
                .orElseThrow(() -> new NotFoundException("Invoice not found: " + invoiceNo));
    }
}
