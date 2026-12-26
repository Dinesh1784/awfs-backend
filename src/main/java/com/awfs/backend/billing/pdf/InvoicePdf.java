package com.awfs.backend.billing.pdf;

import com.awfs.backend.billing.dto.BillingDtos.InvoiceItemResponse;
import com.awfs.backend.billing.dto.BillingDtos.InvoiceResponse;
import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.BaseFont;
import com.lowagie.text.pdf.PdfContentByte;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPCellEvent;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.time.format.DateTimeFormatter;

/**
 * A4 invoice receipt.
 * Header: logo (left) · gym name, address, phone, GSTIN (centre) · invoice no + date (right).
 * Body: member, lines, totals, payment. Footer: member signature (left), admin signature (right).
 * Text uses embedded Noto Sans (has the ₹ glyph).
 */
@Component
@RequiredArgsConstructor
public class InvoicePdf {

    private static final Color PLUM = new Color(0x6D, 0x28, 0xD9);
    private static final Color MUTED = new Color(0x7A, 0x75, 0x90);
    private static final Color LINE = new Color(0xEC, 0xE9, 0xF3);
    private static final Color SOFT = new Color(0xF8, 0xF7, 0xFB);
    private static final DateTimeFormatter D = DateTimeFormatter.ofPattern("dd MMM yyyy");
    private static final DecimalFormat MONEY = new DecimalFormat("#,##,##0.00");

    private static final BaseFont REG = load("fonts/NotoSans-Regular.ttf");
    private static final BaseFont BLD = load("fonts/NotoSans-Bold.ttf");

    private static BaseFont load(String path) {
        try (var in = InvoicePdf.class.getClassLoader().getResourceAsStream(path)) {
            byte[] b = java.util.Objects.requireNonNull(in, path).readAllBytes();
            return BaseFont.createFont(path, BaseFont.IDENTITY_H, BaseFont.EMBEDDED, true, b, null);
        } catch (Exception e) {
            throw new IllegalStateException("Cannot load font " + path, e);
        }
    }

    private static Font font(boolean bold, float size, Color c) {
        return new Font(bold ? BLD : REG, size, Font.NORMAL, c);
    }

    private static final Font TITLE = font(true, 16, PLUM);
    private static final Font BOLD = font(true, 10, Color.BLACK);
    private static final Font NORMAL = font(false, 10, Color.BLACK);
    private static final Font SMALL = font(false, 9, MUTED);
    private static final Font GREEN = font(false, 9, new Color(0x15, 0x80, 0x3D));
    private static final Font HEAD = font(true, 9, Color.WHITE);
    private static final Font BIG = font(true, 13, PLUM);

    private final GymProperties gym;

    public byte[] render(InvoiceResponse inv) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document doc = new Document(PageSize.A4, 36, 36, 36, 36);
        PdfWriter writer = PdfWriter.getInstance(doc, out);
        doc.addTitle("Invoice " + inv.invoiceNo());
        doc.open();

        doc.add(header(inv));
        doc.add(rule());
        doc.add(billTo(inv));
        doc.add(items(inv));
        doc.add(totals(inv));
        doc.add(payment(inv));

        signatures(writer.getDirectContent(), doc);
        if (inv.status().name().equals("CANCELLED")) {
            stamp(writer.getDirectContent(), "CANCELLED");
        }
        doc.close();
        return out.toByteArray();
    }

    // ---------- header ----------

    private PdfPTable header(InvoiceResponse inv) {
        PdfPTable t = new PdfPTable(new float[]{1.2f, 3.6f, 1.8f});
        t.setWidthPercentage(100);

        PdfPCell logo = new PdfPCell();
        logo.setFixedHeight(80);
        logo.setBorder(Rectangle.NO_BORDER);
        logo.setCellEvent(new LogoEvent());
        t.addCell(logo);

        PdfPCell mid = cell(Element.ALIGN_CENTER);
        mid.addElement(center(new Paragraph(gym.name(), TITLE)));
        mid.addElement(center(new Paragraph(gym.address(), SMALL)));
        mid.addElement(center(new Paragraph("Phone: " + gym.phone(), SMALL)));
        mid.addElement(center(new Paragraph("GSTIN: " + gym.gstin(), SMALL)));
        t.addCell(mid);

        PdfPCell right = cell(Element.ALIGN_RIGHT);
        right.addElement(rightP(new Paragraph("INVOICE", BIG)));
        right.addElement(rightP(new Paragraph(inv.invoiceNo(), BOLD)));
        right.addElement(rightP(new Paragraph("Date: " + inv.createdAt().format(D), SMALL)));
        t.addCell(right);
        return t;
    }

    /** Simple vector logo: woman lifting two dumbbells, inside a plum circle. */
    private static final class LogoEvent implements PdfPCellEvent {
        @Override
        public void cellLayout(PdfPCell cell, Rectangle r, PdfContentByte[] canvases) {
            PdfContentByte cb = canvases[PdfPTable.LINECANVAS];
            float cx = r.getLeft() + 38, cy = r.getBottom() + 40, R = 36;
            cb.saveState();
            cb.setColorFill(PLUM);
            cb.circle(cx, cy, R);
            cb.fill();

            cb.setColorFill(Color.WHITE);
            cb.setColorStroke(Color.WHITE);
            cb.setLineCap(PdfContentByte.LINE_CAP_ROUND);
            // head + ponytail
            cb.circle(cx, cy + 17, 5.5f);
            cb.fill();
            cb.setLineWidth(2.5f);
            cb.moveTo(cx + 4, cy + 20);
            cb.curveTo(cx + 10, cy + 22, cx + 11, cy + 14, cx + 8, cy + 10);
            cb.stroke();
            // torso (waist) + skirt-like hips
            cb.setLineWidth(4f);
            cb.moveTo(cx, cy + 10);
            cb.lineTo(cx, cy - 4);
            cb.stroke();
            cb.moveTo(cx - 6, cy - 12);
            cb.lineTo(cx, cy - 3);
            cb.lineTo(cx + 6, cy - 12);
            cb.closePathFillStroke();
            // legs
            cb.setLineWidth(3f);
            cb.moveTo(cx - 3, cy - 12);
            cb.lineTo(cx - 6, cy - 25);
            cb.moveTo(cx + 3, cy - 12);
            cb.lineTo(cx + 6, cy - 25);
            cb.stroke();
            // arms raised
            cb.setLineWidth(2.5f);
            cb.moveTo(cx, cy + 7);
            cb.lineTo(cx - 12, cy + 12);
            cb.lineTo(cx - 15, cy + 24);
            cb.moveTo(cx, cy + 7);
            cb.lineTo(cx + 12, cy + 12);
            cb.lineTo(cx + 15, cy + 24);
            cb.stroke();
            // dumbbells
            dumbbell(cb, cx - 15, cy + 26);
            dumbbell(cb, cx + 15, cy + 26);
            cb.restoreState();
        }

        private static void dumbbell(PdfContentByte cb, float x, float y) {
            cb.setLineWidth(1.6f);
            cb.moveTo(x - 6, y);
            cb.lineTo(x + 6, y);
            cb.stroke();
            cb.rectangle(x - 8, y - 3, 2.5f, 6);
            cb.rectangle(x + 5.5f, y - 3, 2.5f, 6);
            cb.fill();
        }
    }

    // ---------- body ----------

    private PdfPTable billTo(InvoiceResponse inv) {
        PdfPTable t = new PdfPTable(new float[]{1, 1});
        t.setWidthPercentage(100);
        t.setSpacingBefore(8);
        t.setSpacingAfter(12);
        PdfPCell l = cell(Element.ALIGN_LEFT);
        l.addElement(new Paragraph("BILL TO", SMALL));
        l.addElement(new Paragraph(inv.memberName(), BOLD));
        l.addElement(new Paragraph(inv.memberDisplayCode() + "  ·  " + inv.memberMobile(), NORMAL));
        t.addCell(l);
        PdfPCell r = cell(Element.ALIGN_RIGHT);
        r.addElement(rightP(new Paragraph("STATUS", SMALL)));
        String status = inv.status().name().equals("CANCELLED") ? "CANCELLED" : (inv.paid() ? "PAID" : "PAYMENT PENDING");
        r.addElement(rightP(new Paragraph(status, BOLD)));
        t.addCell(r);
        return t;
    }

    private PdfPTable items(InvoiceResponse inv) {
        PdfPTable t = new PdfPTable(new float[]{0.4f, 2.6f, 1.9f, 1.6f, 1.4f, 1.7f});
        t.setWidthPercentage(100);
        t.setHeaderRows(1);
        for (String h : new String[]{"#", "Program", "Period", "Amount", "Discount", "Line total"}) {
            PdfPCell c = new PdfPCell(new Phrase(h, HEAD));
            c.setBackgroundColor(PLUM);
            c.setPadding(6);
            c.setBorder(Rectangle.NO_BORDER);
            c.setHorizontalAlignment(h.equals("#") || h.equals("Program") || h.equals("Period") ? Element.ALIGN_LEFT : Element.ALIGN_RIGHT);
            t.addCell(c);
        }
        int n = 1;
        for (InvoiceItemResponse it : inv.items()) {
            boolean shade = n % 2 == 0;
            t.addCell(row(String.valueOf(n++), NORMAL, Element.ALIGN_LEFT, shade));
            Phrase prog = new Phrase();
            prog.add(new Phrase(it.programName() + " · " + duration(it), BOLD));
            if (it.trainerName() != null) {
                prog.add(new Phrase("\nTrainer: " + it.trainerName(), SMALL));
            }
            if (it.couponCode() != null) {
                prog.add(new Phrase("\nCoupon: " + it.couponCode(), GREEN));
            }
            t.addCell(row(prog, Element.ALIGN_LEFT, shade));
            t.addCell(row(it.startDate().format(D) + "\nto " + it.endDate().format(D), NORMAL, Element.ALIGN_LEFT, shade));
            t.addCell(row(money(it.amount()), NORMAL, Element.ALIGN_RIGHT, shade));
            t.addCell(row(it.discount().signum() > 0 ? "- " + money(it.discount()) : "-", NORMAL, Element.ALIGN_RIGHT, shade));
            t.addCell(row(money(it.lineTotal()), BOLD, Element.ALIGN_RIGHT, shade));
        }
        return t;
    }

    private PdfPTable totals(InvoiceResponse inv) {
        PdfPTable t = new PdfPTable(new float[]{2.2f, 1.8f});
        t.setWidthPercentage(58);
        t.setHorizontalAlignment(Element.ALIGN_RIGHT);
        t.setSpacingBefore(10);
        total(t, "Subtotal", money(inv.subtotal()), NORMAL);
        if (inv.couponDiscount().signum() > 0) {
            total(t, "Coupon " + inv.couponCode(), "- " + money(inv.couponDiscount()), NORMAL);
        }
        if (inv.manualDiscount().signum() > 0) {
            total(t, "Staff discount (" + inv.manualDiscountReason() + ")", "- " + money(inv.manualDiscount()), NORMAL);
        }
        PdfPCell l = new PdfPCell(new Phrase("TOTAL", BIG));
        PdfPCell r = new PdfPCell(new Phrase(money(inv.total()), BIG));
        for (PdfPCell c : new PdfPCell[]{l, r}) {
            c.setBorder(Rectangle.TOP);
            c.setBorderColor(PLUM);
            c.setBorderWidth(1.2f);
            c.setPaddingTop(6);
        }
        r.setHorizontalAlignment(Element.ALIGN_RIGHT);
        t.addCell(l);
        t.addCell(r);
        return t;
    }

    private Paragraph payment(InvoiceResponse inv) {
        Paragraph p = new Paragraph();
        p.setSpacingBefore(14);
        if (inv.paid()) {
            p.add(new Phrase("Paid by " + inv.paymentMode() + " on " + inv.paidOn().format(D), NORMAL));
        } else {
            p.add(new Phrase("Payment pending", BOLD));
        }
        if (inv.paymentNote() != null) {
            p.add(new Phrase("   ·   Note: " + inv.paymentNote(), SMALL));
        }
        return p;
    }

    // ---------- footer ----------

    private void signatures(PdfContentByte cb, Document doc) {
        float y = doc.bottom() + 40;
        float left = doc.left(), right = doc.right(), w = 170;
        cb.saveState();
        cb.setColorStroke(MUTED);
        cb.setLineWidth(0.7f);
        cb.moveTo(left, y);
        cb.lineTo(left + w, y);
        cb.moveTo(right - w, y);
        cb.lineTo(right, y);
        cb.stroke();
        cb.restoreState();
        com.lowagie.text.pdf.ColumnText.showTextAligned(cb, Element.ALIGN_CENTER,
                new Phrase("Member signature", SMALL), left + w / 2, y - 14, 0);
        com.lowagie.text.pdf.ColumnText.showTextAligned(cb, Element.ALIGN_CENTER,
                new Phrase("Authorised signature (Admin)", SMALL), right - w / 2, y - 14, 0);
        com.lowagie.text.pdf.ColumnText.showTextAligned(cb, Element.ALIGN_CENTER,
                new Phrase("This is a computer-generated receipt.", SMALL), (left + right) / 2, doc.bottom() - 8, 0);
    }

    private void stamp(PdfContentByte cb, String text) {
        cb.saveState();
        com.lowagie.text.pdf.PdfGState gs = new com.lowagie.text.pdf.PdfGState();
        gs.setFillOpacity(0.15f);
        cb.setGState(gs);
        com.lowagie.text.pdf.ColumnText.showTextAligned(cb, Element.ALIGN_CENTER,
                new Phrase(text, font(true, 80, Color.RED)), 297, 420, 35);
        cb.restoreState();
    }

    // ---------- helpers ----------

    private static String duration(InvoiceItemResponse it) {
        return switch (it.durationType()) {
            case MONTHLY -> "Monthly";
            case QUARTERLY -> "Quarterly";
            case HALF_YEARLY -> "Half-yearly";
            case ANNUAL -> "Annual";
        };
    }

    private static String money(BigDecimal v) {
        return "₹" + MONEY.format(v);
    }

    private static PdfPCell cell(int align) {
        PdfPCell c = new PdfPCell();
        c.setBorder(Rectangle.NO_BORDER);
        c.setHorizontalAlignment(align);
        c.setVerticalAlignment(Element.ALIGN_MIDDLE);
        return c;
    }

    private static PdfPCell row(String text, Font f, int align, boolean shade) {
        return row(new Phrase(text, f), align, shade);
    }

    private static PdfPCell row(Phrase p, int align, boolean shade) {
        PdfPCell c = new PdfPCell(p);
        c.setPadding(6);
        c.setBorder(Rectangle.BOTTOM);
        c.setBorderColor(LINE);
        c.setHorizontalAlignment(align);
        if (shade) {
            c.setBackgroundColor(SOFT);
        }
        return c;
    }

    private static void total(PdfPTable t, String label, String value, Font f) {
        PdfPCell l = new PdfPCell(new Phrase(label, SMALL));
        PdfPCell r = new PdfPCell(new Phrase(value, f));
        l.setBorder(Rectangle.NO_BORDER);
        r.setBorder(Rectangle.NO_BORDER);
        r.setHorizontalAlignment(Element.ALIGN_RIGHT);
        l.setPaddingBottom(4);
        r.setPaddingBottom(4);
        t.addCell(l);
        t.addCell(r);
    }

    private static Paragraph rule() {
        Paragraph p = new Paragraph(" ");
        p.setSpacingAfter(0);
        com.lowagie.text.pdf.draw.LineSeparator ls = new com.lowagie.text.pdf.draw.LineSeparator(1f, 100, PLUM, Element.ALIGN_CENTER, -2);
        p.add(new com.lowagie.text.Chunk(ls));
        return p;
    }

    private static Paragraph center(Paragraph p) {
        p.setAlignment(Element.ALIGN_CENTER);
        return p;
    }

    private static Paragraph rightP(Paragraph p) {
        p.setAlignment(Element.ALIGN_RIGHT);
        return p;
    }
}
