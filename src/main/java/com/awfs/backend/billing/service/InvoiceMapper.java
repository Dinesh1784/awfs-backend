package com.awfs.backend.billing.service;

import com.awfs.backend.billing.domain.Invoice;
import com.awfs.backend.billing.domain.InvoiceItem;
import com.awfs.backend.billing.domain.Membership;
import com.awfs.backend.billing.dto.BillingDtos.InvoiceItemResponse;
import com.awfs.backend.billing.dto.BillingDtos.InvoiceResponse;
import com.awfs.backend.user.domain.User;

final class InvoiceMapper {
    private InvoiceMapper() {
    }

    static InvoiceResponse toResponse(Invoice i) {
        User m = i.getMember();
        return new InvoiceResponse(i.getInvoiceNo(), m.getPersonCode(), m.getRole().display(m.getPersonCode()),
                m.getName(), m.getMobile(), i.getItems().stream().map(InvoiceMapper::item).toList(),
                i.getSubtotal(), i.getCoupon() == null ? null : i.getCoupon().getCode(), i.getCouponDiscount(),
                i.getManualDiscount(), i.getManualDiscountReason(), i.getTotal(), i.isPaid(), i.getPaidOn(),
                i.getPaymentMode(), i.getPaymentNote(), i.getStatus(), i.getCreatedAt());
    }

    private static InvoiceItemResponse item(InvoiceItem it) {
        Membership ms = it.getMembership();
        User t = ms.getTrainer();
        return new InvoiceItemResponse(ms.getId(), ms.getPlan().getProgram().getName(),
                ms.getPlan().getProgram().getColor(), ms.getPlan().getDurationType(), ms.getStartDate(),
                ms.getEndDate(), t == null ? null : t.getPersonCode(), t == null ? null : t.getName(),
                it.getDescription(), it.getAmount(), it.getCoupon() == null ? null : it.getCoupon().getCode(),
                it.getDiscount(), it.getLineTotal());
    }
}
