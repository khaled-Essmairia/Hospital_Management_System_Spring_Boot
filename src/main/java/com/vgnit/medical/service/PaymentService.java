package com.vgnit.medical.service;

import java.util.List;

import com.vgnit.medical.entity.Payment;
import com.vgnit.medical.entity.PaymentMethod;
import com.vgnit.medical.entity.PaymentStatus;

public interface PaymentService {

    Payment createPayment(Payment payment);

    Payment getPaymentById(Long id);

    List<Payment> getAllPayments();

    Payment updatePayment(Long id, Payment payment);

    void deletePayment(Long id);

    List<Payment> getPaymentsByInvoice(Long invoiceId);

    List<Payment> getPaymentsByStatus(PaymentStatus status);

    List<Payment> getPaymentsByMethod(PaymentMethod method);
}