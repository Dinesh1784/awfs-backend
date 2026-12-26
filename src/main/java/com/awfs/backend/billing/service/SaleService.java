package com.awfs.backend.billing.service;

import com.awfs.backend.billing.dto.BillingDtos.InvoiceResponse;
import com.awfs.backend.billing.dto.BillingDtos.SaleRequest;
import com.awfs.backend.common.exception.ConflictException;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

/**
 * Creates memberships + invoice. If the invoice number (INV-YYYY-epochSeconds) is already taken,
 * waits for the next second and tries again; gives up after 3 attempts. Not transactional itself:
 * each attempt runs in its own transaction in {@link SaleTxService}.
 */
@Service
@RequiredArgsConstructor
public class SaleService {

    private static final Logger log = LoggerFactory.getLogger(SaleService.class);
    static final int MAX_ATTEMPTS = 3;

    private final SaleTxService saleTxService;
    private final InvoiceNumberGenerator numberGenerator;

    public InvoiceResponse create(SaleRequest req) {
        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            String invoiceNo = numberGenerator.next();
            try {
                return saleTxService.create(req, invoiceNo);
            } catch (DataIntegrityViolationException e) {
                if (!isInvoiceNoClash(e)) {
                    throw e;
                }
                log.warn("Invoice number {} already used (attempt {}/{})", invoiceNo, attempt, MAX_ATTEMPTS);
                if (attempt < MAX_ATTEMPTS) {
                    numberGenerator.waitForNextSecond();
                }
            }
        }
        throw new ConflictException("Could not generate invoice number, please retry");
    }

    private static boolean isInvoiceNoClash(DataIntegrityViolationException e) {
        String msg = e.getMostSpecificCause().getMessage();
        return msg != null && msg.contains("uq_invoice_no");
    }
}
