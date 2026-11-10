package com.vgnit.medical.service.impl;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import org.springframework.stereotype.Service;

import com.vgnit.medical.entity.Invoice;
import com.vgnit.medical.entity.InvoiceStatus;
import com.vgnit.medical.entity.Patient;
import com.vgnit.medical.repository.InvoiceRepository;
import com.vgnit.medical.repository.PatientRepository;
import com.vgnit.medical.service.InvoiceService;
import com.vgnit.medical.utils.InvoiceUtils;

import jakarta.transaction.Transactional;

@Service
@Transactional
public class InvoiceServiceImpl implements InvoiceService {

    private final InvoiceRepository invoiceRepository;
    private final PatientRepository patientRepository;

    public InvoiceServiceImpl(InvoiceRepository invoiceRepository,
                              PatientRepository patientRepository) {
        this.invoiceRepository = invoiceRepository;
        this.patientRepository = patientRepository;
    }

    @Override
    public Invoice createInvoice(Invoice invoice) {
        invoice.setId(null);
        invoice.setPatient(resolvePatient(invoice));

        if (invoice.getInvoiceDate() == null) {
            invoice.setInvoiceDate(LocalDate.now());
        }
        if (invoice.getInvoiceNumber() == null || invoice.getInvoiceNumber().isBlank()) {
            invoice.setInvoiceNumber(generateInvoiceNumber());
        } else {
            invoice.setInvoiceNumber(invoice.getInvoiceNumber().trim());
            assertNumberAvailable(invoice.getInvoiceNumber(), null);
        }

        validateAmounts(invoice.getTotalAmount(), invoice.getPaidAmount());
        InvoiceUtils.applyAmounts(invoice, invoice.getPaidAmount());
        return invoiceRepository.save(invoice);
    }

    @Override
    public Invoice getInvoiceById(Long id) {
        return invoiceRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Invoice not found with id: " + id));
    }

    @Override
    public List<Invoice> getAllInvoices() {
        return invoiceRepository.findAll();
    }

    @Override
    public List<Invoice> searchInvoices(String keyword) {
        List<Invoice> all = invoiceRepository.findAll();
        if (keyword == null || keyword.isBlank()) {
            return all;
        }
        String k = keyword.trim().toLowerCase(Locale.ROOT);
        return all.stream().filter(i -> {
            String number = i.getInvoiceNumber() == null ? "" : i.getInvoiceNumber().toLowerCase(Locale.ROOT);
            String status = i.getStatus() == null ? "" : i.getStatus().name().toLowerCase(Locale.ROOT);
            String patient = i.getPatient() == null ? ""
                    : ((i.getPatient().getFirstName() == null ? "" : i.getPatient().getFirstName()) + " "
                    + (i.getPatient().getLastName() == null ? "" : i.getPatient().getLastName()))
                    .toLowerCase(Locale.ROOT);
            return number.contains(k) || status.contains(k) || patient.contains(k);
        }).toList();
    }

    @Override
    public Invoice updateInvoice(Long id, Invoice invoice) {
        Invoice existing = getInvoiceById(id);

        existing.setPatient(resolvePatient(invoice));

        String number = invoice.getInvoiceNumber() == null ? "" : invoice.getInvoiceNumber().trim();
        if (number.isEmpty()) {
            number = existing.getInvoiceNumber();
        }
        assertNumberAvailable(number, existing.getId());
        existing.setInvoiceNumber(number);

        existing.setInvoiceDate(invoice.getInvoiceDate() != null ? invoice.getInvoiceDate() : existing.getInvoiceDate());
        existing.setTotalAmount(invoice.getTotalAmount());
        existing.setStatus(invoice.getStatus());

        // When payments exist they are the source of truth for "paid".
        BigDecimal paid;
        if (existing.getPayments() != null && !existing.getPayments().isEmpty()) {
            paid = InvoiceUtils.sumCompleted(existing.getPayments());
        } else {
            paid = invoice.getPaidAmount();
        }
        validateAmounts(existing.getTotalAmount(), paid);
        InvoiceUtils.applyAmounts(existing, paid);

        return invoiceRepository.save(existing);
    }

    @Override
    public void deleteInvoice(Long id) {
        Invoice existing = getInvoiceById(id);
        if (existing.getPayments() != null && !existing.getPayments().isEmpty()) {
            throw new RuntimeException(
                    "This invoice already has payments. Delete its payments first, or set its status to CANCELLED.");
        }
        invoiceRepository.delete(existing);
    }

    @Override
    public List<Invoice> getInvoicesByStatus(InvoiceStatus status) {
        return invoiceRepository.findByStatus(status);
    }

    @Override
    public List<Invoice> getInvoicesByPatient(Long patientId) {
        return invoiceRepository.findByPatientId(patientId);
    }

    // ---------------------------------------------------------------- helpers

    private Patient resolvePatient(Invoice invoice) {
        if (invoice.getPatient() == null || invoice.getPatient().getId() == null) {
            throw new RuntimeException("Please select a patient.");
        }
        Long patientId = invoice.getPatient().getId();
        return patientRepository.findById(patientId)
                .orElseThrow(() -> new RuntimeException("Patient not found with id: " + patientId));
    }

    private void validateAmounts(BigDecimal total, BigDecimal paid) {
        BigDecimal t = InvoiceUtils.nz(total);
        BigDecimal p = InvoiceUtils.nz(paid);
        if (t.signum() < 0 || p.signum() < 0) {
            throw new RuntimeException("Amounts cannot be negative.");
        }
        if (p.compareTo(t) > 0) {
            throw new RuntimeException("Paid amount cannot be greater than the total amount.");
        }
    }

    private void assertNumberAvailable(String number, Long currentId) {
        Optional<Invoice> other = invoiceRepository.findByInvoiceNumber(number);
        if (other.isPresent() && (currentId == null || !other.get().getId().equals(currentId))) {
            throw new RuntimeException("Invoice number " + number + " already exists.");
        }
    }

    private String generateInvoiceNumber() {
        String prefix = "INV-" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE) + "-";
        long seq = invoiceRepository.count() + 1;
        String candidate = prefix + String.format("%04d", seq);
        while (invoiceRepository.findByInvoiceNumber(candidate).isPresent()) {
            seq++;
            candidate = prefix + String.format("%04d", seq);
        }
        return candidate;
    }
}
