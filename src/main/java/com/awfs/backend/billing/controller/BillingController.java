package com.awfs.backend.billing.controller;

import com.awfs.backend.billing.domain.InvoiceStatus;
import com.awfs.backend.billing.dto.BillingDtos.ActiveRequest;
import com.awfs.backend.billing.dto.BillingDtos.CouponRequest;
import com.awfs.backend.billing.dto.BillingDtos.CouponResponse;
import com.awfs.backend.billing.dto.BillingDtos.InvoiceResponse;
import com.awfs.backend.billing.dto.BillingDtos.InvoiceStatsResponse;
import com.awfs.backend.billing.dto.BillingDtos.MembershipResponse;
import com.awfs.backend.billing.dto.BillingDtos.PaymentRequest;
import com.awfs.backend.billing.dto.BillingDtos.QuoteResponse;
import com.awfs.backend.billing.dto.BillingDtos.SaleRequest;
import com.awfs.backend.billing.dto.BillingDtos.MonthTotal;
import com.awfs.backend.billing.pdf.InvoicePdf;
import com.awfs.backend.billing.service.CouponService;
import com.awfs.backend.billing.service.InvoiceCsv;
import com.awfs.backend.billing.service.Period;
import com.awfs.backend.billing.service.InvoiceService;
import com.awfs.backend.billing.service.QuoteService;
import com.awfs.backend.billing.service.SaleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class BillingController {

    private final QuoteService quoteService;
    private final SaleService saleService;
    private final InvoiceService invoiceService;
    private final CouponService couponService;
    private final Clock clock;
    private final InvoicePdf invoicePdf;

    // Sales
    @PostMapping("/sales/preview")
    public QuoteResponse preview(@Valid @RequestBody SaleRequest req) {
        return quoteService.preview(req);
    }

    @PostMapping("/sales")
    @ResponseStatus(HttpStatus.CREATED)
    public InvoiceResponse sell(@Valid @RequestBody SaleRequest req) {
        return saleService.create(req);
    }

    // Invoices
    @GetMapping("/invoices")
    public Page<InvoiceResponse> invoices(@RequestParam(required = false) String memberCode,
                                          @RequestParam(required = false) Boolean paid,
                                          @RequestParam(required = false) InvoiceStatus status,
                                          @RequestParam(required = false) String q,
                                          @RequestParam(required = false) LocalDate from,
                                          @RequestParam(required = false) LocalDate to,
                                          @RequestParam(defaultValue = "false") boolean all,
                                          @RequestParam(defaultValue = "0") int page,
                                          @RequestParam(defaultValue = "20") int size) {
        // A member's invoice history is always all-time unless dates are given.
        boolean allTime = all || (memberCode != null && from == null && to == null);
        return invoiceService.list(memberCode, paid, status, q, Period.of(from, to, allTime, clock), page, size);
    }

    @GetMapping("/invoices/stats")
    public InvoiceStatsResponse invoiceStats(@RequestParam(required = false) LocalDate from,
                                             @RequestParam(required = false) LocalDate to,
                                             @RequestParam(defaultValue = "false") boolean all) {
        return invoiceService.stats(Period.of(from, to, all, clock));
    }

    @GetMapping("/invoices/monthly")
    public List<MonthTotal> monthly(@RequestParam(required = false) Integer year) {
        return invoiceService.monthly(year != null ? year : LocalDate.now(clock).getYear());
    }

    @GetMapping(value = "/invoices/export.csv", produces = "text/csv")
    public ResponseEntity<byte[]> export(@RequestParam(required = false) Boolean paid,
                                         @RequestParam(required = false) InvoiceStatus status,
                                         @RequestParam(required = false) String q,
                                         @RequestParam(required = false) LocalDate from,
                                         @RequestParam(required = false) LocalDate to,
                                         @RequestParam(defaultValue = "false") boolean all) {
        Period p = Period.of(from, to, all, clock);
        byte[] csv = InvoiceCsv.write(invoiceService.export(paid, status, q, p));
        String name = all ? "invoices-all.csv" : "invoices-" + p.from() + "-to-" + p.to() + ".csv";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + name + "\"")
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .body(csv);
    }

    @GetMapping("/invoices/{invoiceNo}")
    public InvoiceResponse invoice(@PathVariable String invoiceNo) {
        return invoiceService.get(invoiceNo);
    }

    @GetMapping(value = "/invoices/{invoiceNo}/pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> pdf(@PathVariable String invoiceNo,
                                      @RequestParam(defaultValue = "false") boolean download) {
        InvoiceResponse inv = invoiceService.get(invoiceNo);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        (download ? "attachment" : "inline") + "; filename=\"" + inv.invoiceNo() + ".pdf\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(invoicePdf.render(inv));
    }

    @PatchMapping("/invoices/{invoiceNo}/payment")
    public InvoiceResponse payment(@PathVariable String invoiceNo, @Valid @RequestBody PaymentRequest req) {
        return invoiceService.updatePayment(invoiceNo, req);
    }

    @PostMapping("/invoices/{invoiceNo}/cancel")
    public InvoiceResponse cancel(@PathVariable String invoiceNo) {
        return invoiceService.cancel(invoiceNo);
    }

    // Memberships
    @GetMapping("/users/{personCode}/memberships")
    public Page<MembershipResponse> memberships(@PathVariable String personCode,
                                                @RequestParam(defaultValue = "0") int page,
                                                @RequestParam(defaultValue = "15") int size) {
        return invoiceService.memberships(personCode, page, size);
    }

    @GetMapping("/users/{personCode}/memberships/summary")
    public com.awfs.backend.billing.dto.BillingDtos.MembershipSummary membershipSummary(
            @PathVariable String personCode, @RequestParam(defaultValue = "3") int recent) {
        return invoiceService.membershipSummary(personCode, Math.min(Math.max(recent, 0), 20));
    }

    // Coupons
    @GetMapping("/coupons")
    public List<CouponResponse> coupons(@RequestParam(required = false) Boolean active) {
        return couponService.list(active);
    }

    @PostMapping("/coupons")
    @ResponseStatus(HttpStatus.CREATED)
    public CouponResponse createCoupon(@Valid @RequestBody CouponRequest req) {
        return couponService.create(req);
    }

    @PutMapping("/coupons/{code}")
    public CouponResponse updateCoupon(@PathVariable String code, @Valid @RequestBody CouponRequest req) {
        return couponService.update(code, req);
    }

    @PatchMapping("/coupons/{code}/status")
    public CouponResponse couponStatus(@PathVariable String code, @Valid @RequestBody ActiveRequest req) {
        return couponService.setActive(code, req.active());
    }
}
