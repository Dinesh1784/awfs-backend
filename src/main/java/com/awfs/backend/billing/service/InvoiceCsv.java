package com.awfs.backend.billing.service;

import com.awfs.backend.billing.dto.BillingDtos.InvoiceItemResponse;
import com.awfs.backend.billing.dto.BillingDtos.InvoiceResponse;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

/** Invoice list as CSV for Excel (UTF-8 with BOM so ₹ and names show correctly). */
public final class InvoiceCsv {

    private static final DateTimeFormatter D = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final String[] HEADER = {"Invoice no", "Created", "Member code", "Member name", "Mobile",
            "Programs", "Amount", "Line discounts", "Invoice coupon", "Coupon discount", "Staff discount",
            "Staff discount reason", "Total", "Paid", "Payment mode", "Paid on", "Status"};

    private InvoiceCsv() {
    }

    public static byte[] write(List<InvoiceResponse> invoices) {
        StringBuilder sb = new StringBuilder("\uFEFF");
        row(sb, HEADER);
        for (InvoiceResponse i : invoices) {
            BigDecimal amount = i.items().stream().map(InvoiceItemResponse::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal lineDisc = i.items().stream().map(InvoiceItemResponse::discount).reduce(BigDecimal.ZERO, BigDecimal::add);
            String programs = i.items().stream()
                    .map(it -> it.programName() + " " + it.durationType() + " (" + it.startDate() + " to " + it.endDate() + ")"
                            + (it.couponCode() == null ? "" : " [" + it.couponCode() + "]"))
                    .collect(Collectors.joining("; "));
            row(sb, i.invoiceNo(), i.createdAt().format(D), i.memberDisplayCode(), i.memberName(), i.memberMobile(),
                    programs, amount.toPlainString(), lineDisc.toPlainString(), nz(i.couponCode()),
                    i.couponDiscount().toPlainString(), i.manualDiscount().toPlainString(), nz(i.manualDiscountReason()),
                    i.total().toPlainString(), i.paid() ? "Yes" : "No",
                    i.paymentMode() == null ? "" : i.paymentMode().name(),
                    i.paidOn() == null ? "" : i.paidOn().format(D), i.status().name());
        }
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    private static String nz(String s) {
        return s == null ? "" : s;
    }

    private static void row(StringBuilder sb, String... cells) {
        for (int c = 0; c < cells.length; c++) {
            if (c > 0) {
                sb.append(',');
            }
            String v = cells[c];
            // Stop Excel treating text as a formula.
            if (!v.isEmpty() && "=+-@".indexOf(v.charAt(0)) >= 0 && !v.matches("-?\\d+(\\.\\d+)?")) {
                v = "'" + v;
            }
            if (v.contains(",") || v.contains("\"") || v.contains("\n")) {
                v = "\"" + v.replace("\"", "\"\"") + "\"";
            }
            sb.append(v);
        }
        sb.append("\r\n");
    }
}
