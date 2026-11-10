package com.vgnit.medical.controller;

import java.util.List;
import java.util.Locale;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.vgnit.medical.entity.Invoice;
import com.vgnit.medical.entity.InvoiceStatus;
import com.vgnit.medical.entity.Payment;
import com.vgnit.medical.entity.PaymentMethod;
import com.vgnit.medical.entity.PaymentStatus;
import com.vgnit.medical.service.InvoiceService;
import com.vgnit.medical.service.PaymentService;

@Controller
@RequestMapping("/payments")
public class PaymentViewController {

    private final PaymentService paymentService;
    private final InvoiceService invoiceService;

    public PaymentViewController(PaymentService paymentService,
                                 InvoiceService invoiceService) {
        this.paymentService = paymentService;
        this.invoiceService = invoiceService;
    }

    // ------------------------------------------------------------------ list

    @GetMapping
    public String listPayments(@RequestParam(value = "keyword", required = false) String keyword, Model model) {
        List<Payment> payments = paymentService.getAllPayments();
        if (keyword != null && !keyword.isBlank()) {
            String k = keyword.trim().toLowerCase(Locale.ROOT);
            payments = payments.stream().filter(p -> matches(p, k)).toList();
        }
        model.addAttribute("payments", payments);
        model.addAttribute("keyword", keyword);
        return "payment-list";
    }

    // ------------------------------------------------------------------- add

    @GetMapping("/add")
    public String showAddForm(@RequestParam(value = "invoiceId", required = false) Long invoiceId, Model model) {
        Payment payment = new Payment();
        Invoice invoice = new Invoice();
        invoice.setId(invoiceId);
        payment.setInvoice(invoice);          // th:field="*{invoice.id}" needs a non-null invoice
        payment.setPaymentMethod(PaymentMethod.CASH);
        fillAddModel(model, payment);
        return "add-payment";
    }

    @PostMapping("/save")
    public String savePayment(@ModelAttribute("payment") Payment payment,
                              Model model,
                              RedirectAttributes redirect) {
        try {
            Payment saved = paymentService.createPayment(payment);
            redirect.addFlashAttribute("msg", "Payment " + saved.getPaymentReference() + " recorded successfully.");
            return "redirect:/payments";
        } catch (RuntimeException ex) {
            if (payment.getInvoice() == null) {
                payment.setInvoice(new Invoice());
            }
            fillAddModel(model, payment);
            model.addAttribute("error", ex.getMessage());
            return "add-payment";
        }
    }

    // ---------------------------------------------------------------- delete

    @GetMapping("/delete/{id}")
    public String deletePayment(@PathVariable Long id, RedirectAttributes redirect) {
        try {
            paymentService.deletePayment(id);
            redirect.addFlashAttribute("msgd", "Payment deleted and invoice balance updated.");
        } catch (RuntimeException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/payments";
    }

    // ------------------------------------------------------------------ edit

    @GetMapping("/edit/{id}")
    public String editPayment(@PathVariable Long id, Model model, RedirectAttributes redirect) {
        try {
            model.addAttribute("payment", paymentService.getPaymentById(id));
            model.addAttribute("methods", PaymentMethod.values());
            model.addAttribute("statuses", PaymentStatus.values());
            return "edit-payment";
        } catch (RuntimeException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
            return "redirect:/payments";
        }
    }

    @PostMapping("/update/{id}")
    public String updatePayment(@PathVariable Long id,
                                @ModelAttribute("payment") Payment payment,
                                RedirectAttributes redirect) {
        try {
            paymentService.updatePayment(id, payment);
            redirect.addFlashAttribute("msgu", "Payment updated and invoice balance recalculated.");
            return "redirect:/payments";
        } catch (RuntimeException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
            return "redirect:/payments/edit/" + id;
        }
    }

    // --------------------------------------------------------------- helpers

    private void fillAddModel(Model model, Payment payment) {
        model.addAttribute("payment", payment);
        // Only invoices that can still receive money
        List<Invoice> open = invoiceService.getAllInvoices().stream()
                .filter(i -> i.getStatus() != InvoiceStatus.CANCELLED && i.getStatus() != InvoiceStatus.REFUNDED)
                .filter(i -> i.getRemainingAmount() != null && i.getRemainingAmount().signum() > 0)
                .toList();
        model.addAttribute("invoices", open);
        model.addAttribute("methods", PaymentMethod.values());
    }

    private boolean matches(Payment p, String k) {
        String invoiceNo = p.getInvoice() == null || p.getInvoice().getInvoiceNumber() == null ? ""
                : p.getInvoice().getInvoiceNumber().toLowerCase(Locale.ROOT);
        String patient = "";
        if (p.getInvoice() != null && p.getInvoice().getPatient() != null) {
            String f = p.getInvoice().getPatient().getFirstName();
            String l = p.getInvoice().getPatient().getLastName();
            patient = ((f == null ? "" : f) + " " + (l == null ? "" : l)).toLowerCase(Locale.ROOT);
        }
        String ref = p.getPaymentReference() == null ? "" : p.getPaymentReference().toLowerCase(Locale.ROOT);
        String txn = p.getTransactionReference() == null ? "" : p.getTransactionReference().toLowerCase(Locale.ROOT);
        String method = p.getPaymentMethod() == null ? "" : p.getPaymentMethod().name().toLowerCase(Locale.ROOT);
        return invoiceNo.contains(k) || patient.contains(k) || ref.contains(k) || txn.contains(k) || method.contains(k);
    }
}
