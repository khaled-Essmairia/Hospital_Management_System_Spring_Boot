package com.vgnit.medical.utils;

import java.math.BigDecimal;
import java.util.Collection;

import com.vgnit.medical.entity.Invoice;
import com.vgnit.medical.entity.InvoiceStatus;
import com.vgnit.medical.entity.Payment;
import com.vgnit.medical.entity.PaymentStatus;

/**
 * Single place where invoice amounts and status are computed, so the
 * invoice and payment services can never disagree with each other.
 */
public final class InvoiceUtils {

    private InvoiceUtils() {
    }

    public static BigDecimal nz(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    /** Sum of all COMPLETED payments. */
    public static BigDecimal sumCompleted(Collection<Payment> payments) {
        BigDecimal sum = BigDecimal.ZERO;
        if (payments == null) {
            return sum;
        }
        for (Payment p : payments) {
            if (p != null && p.getStatus() == PaymentStatus.COMPLETED && p.getAmount() != null) {
                sum = sum.add(p.getAmount());
            }
        }
        return sum;
    }

    /**
     * Recomputes paid / remaining amounts from the given paid value and derives
     * the status. Statuses that are chosen manually (DRAFT, CANCELLED, REFUNDED,
     * OVERDUE) are kept as long as the invoice is not fully paid.
     */
    public static void applyAmounts(Invoice invoice, BigDecimal paid) {
        BigDecimal total = nz(invoice.getTotalAmount());
        paid = nz(paid);

        invoice.setTotalAmount(total);
        invoice.setPaidAmount(paid);
        invoice.setRemainingAmount(total.subtract(paid).max(BigDecimal.ZERO));

        InvoiceStatus current = invoice.getStatus();
        boolean manual = current == InvoiceStatus.DRAFT
                || current == InvoiceStatus.CANCELLED
                || current == InvoiceStatus.REFUNDED;

        if (manual) {
            return;
        }
        if (total.signum() > 0 && paid.compareTo(total) >= 0) {
            invoice.setStatus(InvoiceStatus.PAID);
        } else if (paid.signum() > 0) {
            invoice.setStatus(InvoiceStatus.PARTIALLY_PAID);
        } else if (current != InvoiceStatus.OVERDUE) {
            invoice.setStatus(InvoiceStatus.PENDING);
        }
    }
}
