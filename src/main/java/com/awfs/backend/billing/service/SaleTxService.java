package com.awfs.backend.billing.service;

import com.awfs.backend.billing.domain.Coupon;
import com.awfs.backend.billing.domain.CouponRedemption;
import com.awfs.backend.billing.domain.Invoice;
import com.awfs.backend.billing.domain.InvoiceItem;
import com.awfs.backend.billing.domain.InvoiceStatus;
import com.awfs.backend.billing.domain.Membership;
import com.awfs.backend.billing.domain.MembershipStatus;
import com.awfs.backend.billing.domain.RedemptionStatus;
import com.awfs.backend.billing.dto.BillingDtos.InvoiceResponse;
import com.awfs.backend.billing.dto.BillingDtos.SaleRequest;
import com.awfs.backend.billing.repository.CouponRedemptionRepository;
import com.awfs.backend.billing.repository.CouponRepository;
import com.awfs.backend.billing.repository.InvoiceRepository;
import com.awfs.backend.billing.repository.MembershipRepository;
import com.awfs.backend.common.exception.BadRequestException;
import com.awfs.backend.common.exception.ConflictException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;

/** One attempt at saving a sale, in its own transaction (so a duplicate invoice number can be retried). */
@Service
@RequiredArgsConstructor
public class SaleTxService {

    private final QuoteService quoteService;
    private final MembershipRepository membershipRepository;
    private final InvoiceRepository invoiceRepository;
    private final CouponRepository couponRepository;
    private final CouponRedemptionRepository redemptionRepository;
    private final Clock clock;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public InvoiceResponse create(SaleRequest req, String invoiceNo) {
        if (req.isPaid() && req.paymentMode() == null) {
            throw new BadRequestException("Payment mode is required when marked as paid");
        }
        QuoteService.Quote q = quoteService.build(req);

        Invoice inv = new Invoice();
        inv.setInvoiceNo(invoiceNo);
        inv.setMember(q.member());
        inv.setSubtotal(q.subtotal());
        inv.setCoupon(q.invoiceCoupon());
        inv.setCouponDiscount(q.couponDiscount());
        inv.setManualDiscount(q.manualDiscount());
        inv.setManualDiscountReason(q.manualDiscountReason());
        inv.setTotal(q.total());
        inv.setPaid(req.isPaid());
        inv.setPaidOn(req.isPaid() ? LocalDate.now(clock) : null);
        inv.setPaymentMode(req.isPaid() ? req.paymentMode() : null);
        inv.setPaymentNote(blankToNull(req.paymentNote()));
        inv.setStatus(InvoiceStatus.ACTIVE);

        for (QuoteService.Line l : q.lines()) {
            Membership ms = new Membership();
            ms.setMember(q.member());
            ms.setPlan(l.plan());
            ms.setTrainer(l.trainer());
            ms.setStartDate(l.start());
            ms.setEndDate(l.end());
            ms.setPrice(l.amount()); // price at time of sale
            ms.setStatus(MembershipStatus.ACTIVE);
            membershipRepository.save(ms);

            InvoiceItem it = new InvoiceItem();
            it.setInvoice(inv);
            it.setMembership(ms);
            it.setDescription(l.description());
            it.setAmount(l.amount()); // price at time of sale
            it.setCoupon(l.coupon());
            it.setDiscount(l.discount());
            it.setLineTotal(l.lineTotal());
            inv.getItems().add(it);
        }
        invoiceRepository.saveAndFlush(inv); // flush now so a duplicate invoice_no fails inside this attempt

        q.lines().stream().map(QuoteService.Line::coupon).filter(c -> c != null).forEach(c -> redeem(c, inv));
        if (q.invoiceCoupon() != null) {
            redeem(q.invoiceCoupon(), inv);
        }
        redemptionRepository.flush();
        return InvoiceMapper.toResponse(inv);
    }

    private void redeem(Coupon c, Invoice inv) {
        if (couponRepository.takeUse(c.getId()) == 0) {
            throw new ConflictException("Coupon " + c.getCode() + " has reached its usage limit");
        }
        CouponRedemption r = new CouponRedemption();
        r.setCoupon(c);
        r.setMember(inv.getMember());
        r.setInvoice(inv);
        r.setStatus(RedemptionStatus.ACTIVE);
        redemptionRepository.save(r);
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
