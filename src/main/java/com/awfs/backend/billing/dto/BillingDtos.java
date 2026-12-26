package com.awfs.backend.billing.dto;

import com.awfs.backend.billing.domain.CouponScope;
import com.awfs.backend.billing.domain.DiscountType;
import com.awfs.backend.billing.domain.InvoiceStatus;
import com.awfs.backend.billing.domain.PaymentMode;
import com.awfs.backend.program.domain.DurationType;
import com.awfs.backend.program.domain.ProgramColor;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public final class BillingDtos {

    private BillingDtos() {
    }

    // ---------- Sale (new memberships + one invoice) ----------

    /** startDate null = day after the member's current membership in that program ends, else today. */
    public record SaleItem(@NotNull UUID planId, LocalDate startDate, String trainerCode, String couponCode) {
    }

    public record SaleRequest(
            @NotBlank String memberCode,
            @NotEmpty @Size(max = 10) List<@Valid SaleItem> items,
            String invoiceCouponCode,
            @DecimalMin("0.00") @Digits(integer = 8, fraction = 2) BigDecimal manualDiscount,
            @Size(max = 255) String manualDiscountReason,
            Boolean paid,
            PaymentMode paymentMode,
            @Size(max = 255) String paymentNote) {
        public boolean isPaid() {
            return Boolean.TRUE.equals(paid);
        }
    }

    public record QuoteLineResponse(UUID planId, String programName, ProgramColor programColor,
                                    DurationType durationType, LocalDate startDate, LocalDate endDate,
                                    String trainerCode, String description, BigDecimal amount,
                                    String couponCode, BigDecimal discount, BigDecimal lineTotal) {
    }

    public record QuoteResponse(String memberCode, List<QuoteLineResponse> lines, BigDecimal subtotal,
                                String invoiceCouponCode, BigDecimal couponDiscount,
                                BigDecimal manualDiscount, BigDecimal total) {
    }

    // ---------- Invoices ----------

    public record InvoiceItemResponse(UUID membershipId, String programName, ProgramColor programColor,
                                      DurationType durationType, LocalDate startDate, LocalDate endDate,
                                      String trainerCode, String trainerName, String description,
                                      BigDecimal amount, String couponCode, BigDecimal discount,
                                      BigDecimal lineTotal) {
    }

    public record InvoiceResponse(String invoiceNo, String memberCode, String memberDisplayCode, String memberName,
                                  String memberMobile, List<InvoiceItemResponse> items, BigDecimal subtotal,
                                  String couponCode, BigDecimal couponDiscount, BigDecimal manualDiscount,
                                  String manualDiscountReason, BigDecimal total, boolean paid, LocalDate paidOn,
                                  PaymentMode paymentMode, String paymentNote, InvoiceStatus status,
                                  LocalDateTime createdAt) {
    }

    public record PaymentRequest(@jakarta.validation.constraints.NotNull Boolean paid, PaymentMode paymentMode, LocalDate paidOn,
                                 @Size(max = 255) String paymentNote) {
    }

    public record InvoiceStatsResponse(LocalDate from, LocalDate to, long invoices, BigDecimal billed,
                                       BigDecimal collected, BigDecimal pending, BigDecimal allTimePending,
                                       long allTimeUnpaidCount) {
    }

    public record MonthTotal(int month, BigDecimal billed, BigDecimal collected) {
    }

    // ---------- Memberships ----------

    /** state: UPCOMING / ACTIVE / EXPIRED / CANCELLED (UPCOMING = active but not started yet). */
    public record MembershipResponse(UUID id, String programName, ProgramColor programColor,
                                     DurationType durationType, LocalDate startDate, LocalDate endDate,
                                     BigDecimal price, String state, String trainerCode, String trainerName,
                                     String invoiceNo, boolean paid, long daysLeft) {
    }

    /** Member card: current/upcoming + a few recent past, and the total for "Full history (N)". */
    public record MembershipSummary(List<MembershipResponse> current, List<MembershipResponse> recentPast, long total) {
    }

    // ---------- Coupons ----------

    public record CouponRequest(
            @NotBlank @Pattern(regexp = "^[A-Za-z0-9_-]{3,20}$", message = "3-20 letters, digits, - or _") String code,
            @Size(max = 255) String description,
            @NotNull CouponScope scope,
            UUID programId,
            @NotNull DiscountType discountType,
            @NotNull @DecimalMin("0.01") @Digits(integer = 8, fraction = 2) BigDecimal discountValue,
            @DecimalMin("0.01") @Digits(integer = 8, fraction = 2) BigDecimal maxDiscount,
            @DecimalMin("0.00") @Digits(integer = 8, fraction = 2) BigDecimal minAmount,
            @NotNull LocalDate validFrom,
            LocalDate validTo,
            @Min(1) Integer usageLimit) {
    }

    public record CouponResponse(String code, String description, CouponScope scope, UUID programId,
                                 String programName, DiscountType discountType, BigDecimal discountValue,
                                 BigDecimal maxDiscount, BigDecimal minAmount, LocalDate validFrom,
                                 LocalDate validTo, Integer usageLimit, int usedCount, boolean active) {
    }

    public record ActiveRequest(@NotNull Boolean active) {
    }
}
