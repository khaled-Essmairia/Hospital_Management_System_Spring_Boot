package com.vgnit.medical.service;

import java.util.List;

import com.vgnit.medical.entity.Invoice;
import com.vgnit.medical.entity.InvoiceStatus;

public interface InvoiceService {

    Invoice createInvoice(Invoice invoice);

    Invoice getInvoiceById(Long id);

    List<Invoice> getAllInvoices();

    /** Search by invoice number, patient name or status (null/blank = all). */
    List<Invoice> searchInvoices(String keyword);

    Invoice updateInvoice(Long id, Invoice invoice);

    void deleteInvoice(Long id);

    List<Invoice> getInvoicesByStatus(InvoiceStatus status);

    List<Invoice> getInvoicesByPatient(Long patientId);
}
