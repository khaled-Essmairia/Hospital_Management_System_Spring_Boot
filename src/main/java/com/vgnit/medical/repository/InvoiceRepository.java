package com.vgnit.medical.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.stereotype.Repository;

import com.vgnit.medical.entity.Invoice;
import com.vgnit.medical.entity.InvoiceStatus;

import jakarta.persistence.LockModeType;

@Repository
public interface InvoiceRepository extends JpaRepository<Invoice, Long> {

	//@Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Invoice> findByInvoiceNumber(String invoiceNumber);

    List<Invoice> findByStatus(InvoiceStatus status);

    List<Invoice> findByPatientId(Long patientId);
}
