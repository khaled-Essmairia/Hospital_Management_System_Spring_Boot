package com.vgnit.medical.service.impl;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

import org.springframework.stereotype.Service;

import com.vgnit.medical.entity.Invoice;
import com.vgnit.medical.entity.InvoiceStatus;
import com.vgnit.medical.entity.Payment;
import com.vgnit.medical.entity.PaymentMethod;
import com.vgnit.medical.entity.PaymentStatus;
import com.vgnit.medical.repository.InvoiceRepository;
import com.vgnit.medical.repository.PaymentRepository;
import com.vgnit.medical.service.PaymentService;
import com.vgnit.medical.utils.InvoiceUtils;

import jakarta.transaction.Transactional;

@Service
@Transactional
public class PaymentServiceImpl implements PaymentService {

    private final PaymentRepository paymentRepository;
    private final InvoiceRepository invoiceRepository;

    public PaymentServiceImpl(PaymentRepository paymentRepository,
                              InvoiceRepository invoiceRepository) {
        this.paymentRepository = paymentRepository;
        this.invoiceRepository = invoiceRepository;
    }

    @Override
    public Payment createPayment(Payment payment) {
        if (payment.getInvoice() == null || payment.getInvoice().getId() == null) {
            throw new RuntimeException("Please select an invoice.");
        }
        Invoice invoice = invoiceRepository.findById(payment.getInvoice().getId())
                .orElseThrow(() -> new RuntimeException("Invoice not found"));

        if (invoice.getStatus() == InvoiceStatus.CANCELLED || invoice.getStatus() == InvoiceStatus.REFUNDED) {
            throw new RuntimeException("Cannot add a payment to a " + invoice.getStatus() + " invoice.");
        }
        if (payment.getAmount() == null || payment.getAmount().signum() <= 0) {
            throw new RuntimeException("Payment amount must be greater than zero.");
        }

        BigDecimal alreadyPaid = InvoiceUtils.sumCompleted(paymentRepository.findByInvoiceId(invoice.getId()));
        BigDecimal outstanding = InvoiceUtils.nz(invoice.getTotalAmount()).subtract(alreadyPaid);
        if (payment.getAmount().compareTo(outstanding) > 0) {
            throw new RuntimeException("Payment amount (" + payment.getAmount()
                    + ") exceeds the remaining balance of the invoice (" + outstanding.max(BigDecimal.ZERO) + ").");
        }

        LocalDateTime now = LocalDateTime.now();
        payment.setId(null);
        payment.setInvoice(invoice);
        payment.setPaymentDate(now);
        payment.setCreatedAt(now);
        payment.setUpdatedAt(now);
        payment.setStatus(PaymentStatus.COMPLETED);
        if (payment.getPaymentMethod() == null) {
            payment.setPaymentMethod(PaymentMethod.CASH);
        }
        if (payment.getPaymentReference() == null || payment.getPaymentReference().isBlank()) {
            payment.setPaymentReference("PAY-" + now.format(DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS")));
        }

        Payment saved = paymentRepository.save(payment);
        refreshInvoice(invoice);
        return saved;
    }

    @Override
    public Payment getPaymentById(Long id) {
        return paymentRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Payment not found with id: " + id));
    }

    @Override
    public List<Payment> getAllPayments() {
        return paymentRepository.findAll();
    }

    @Override
    public Payment updatePayment(Long id, Payment payment) {
        Payment existing = getPaymentById(id);

        if (payment.getAmount() == null || payment.getAmount().signum() <= 0) {
            throw new RuntimeException("Payment amount must be greater than zero.");
        }

        existing.setAmount(payment.getAmount());
        existing.setPaymentMethod(payment.getPaymentMethod() != null ? payment.getPaymentMethod() : existing.getPaymentMethod());
        existing.setStatus(payment.getStatus() != null ? payment.getStatus() : existing.getStatus());
        existing.setTransactionReference(payment.getTransactionReference());
        existing.setNotes(payment.getNotes());
        existing.setUpdatedAt(LocalDateTime.now());

        Invoice invoice = existing.getInvoice();
        if (invoice != null) {
            paymentRepository.saveAndFlush(existing);
            BigDecimal paid = InvoiceUtils.sumCompleted(paymentRepository.findByInvoiceId(invoice.getId()));
            if (paid.compareTo(InvoiceUtils.nz(invoice.getTotalAmount())) > 0) {
                throw new RuntimeException("Total of the payments would exceed the invoice amount ("
                        + invoice.getTotalAmount() + ").");
            }
            refreshInvoice(invoice);
        } else {
            paymentRepository.save(existing);
        }
        return existing;
    }

    @Override
    public void deletePayment(Long id) {
        Payment existing = getPaymentById(id);
        Invoice invoice = existing.getInvoice();
        paymentRepository.delete(existing);
        paymentRepository.flush();
        if (invoice != null) {
            refreshInvoice(invoice);
        }
    }

    @Override
    public List<Payment> getPaymentsByInvoice(Long invoiceId) {
        return paymentRepository.findByInvoiceId(invoiceId);
    }

    @Override
    public List<Payment> getPaymentsByStatus(PaymentStatus status) {
        return paymentRepository.findByStatus(status);
    }

    @Override
    public List<Payment> getPaymentsByMethod(PaymentMethod method) {
        return paymentRepository.findByPaymentMethod(method);
    }

    /** Re-derives paid / remaining / status of the invoice from its payments. */
    private void refreshInvoice(Invoice invoice) {
        paymentRepository.flush();
        BigDecimal paid = InvoiceUtils.sumCompleted(paymentRepository.findByInvoiceId(invoice.getId()));
        InvoiceUtils.applyAmounts(invoice, paid);
        invoiceRepository.save(invoice);
    }
}
