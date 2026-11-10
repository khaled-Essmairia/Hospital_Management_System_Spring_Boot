package com.vgnit.medical.controller;

import java.time.LocalDate;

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
import com.vgnit.medical.entity.Patient;
import com.vgnit.medical.service.InvoiceService;
import com.vgnit.medical.service.PatientService;
import com.vgnit.medical.service.PaymentService;

@Controller
@RequestMapping("/invoices")
public class InvoiceViewController {

    private final InvoiceService invoiceService;
    private final PatientService patientService;
    private final PaymentService paymentService;

    public InvoiceViewController(InvoiceService invoiceService,
                                 PatientService patientService,
                                 PaymentService paymentService) {
        this.invoiceService = invoiceService;
        this.patientService = patientService;
        this.paymentService = paymentService;
    }

    // ------------------------------------------------------------------ list

    @GetMapping
    public String listInvoices(@RequestParam(value = "keyword", required = false) String keyword, Model model) {
        model.addAttribute("invoices", invoiceService.searchInvoices(keyword));
        model.addAttribute("keyword", keyword);
        return "invoice-list";
    }

    // ------------------------------------------------------------------- add

    @GetMapping("/add")
    public String showAddForm(@RequestParam(value = "patientId", required = false) Long patientId, Model model) {
        Invoice invoice = new Invoice();
        Patient patient = new Patient();
        patient.setId(patientId);
        invoice.setPatient(patient);          // th:field="*{patient.id}" needs a non-null patient
        invoice.setInvoiceDate(LocalDate.now());
        invoice.setStatus(InvoiceStatus.PENDING);
        fillFormModel(model, invoice);
        return "add-invoice";
    }

    @PostMapping("/save")
    public String saveInvoice(@ModelAttribute("invoice") Invoice invoice,
                              Model model,
                              RedirectAttributes redirect) {
        try {
            Invoice saved = invoiceService.createInvoice(invoice);
            redirect.addFlashAttribute("msg", "Invoice " + saved.getInvoiceNumber() + " created successfully.");
            return "redirect:/invoices/" + saved.getId();
        } catch (RuntimeException ex) {
            if (invoice.getPatient() == null) {
                invoice.setPatient(new Patient());
            }
            fillFormModel(model, invoice);
            model.addAttribute("error", ex.getMessage());
            return "add-invoice";
        }
    }

    // ------------------------------------------------------------------ edit

    @GetMapping("/edit/{id}")
    public String showEditForm(@PathVariable Long id, Model model, RedirectAttributes redirect) {
        try {
            Invoice invoice = invoiceService.getInvoiceById(id);
            if (invoice.getPatient() == null) {
                invoice.setPatient(new Patient());
            }
            fillFormModel(model, invoice);
            model.addAttribute("hasPayments", invoice.getPayments() != null && !invoice.getPayments().isEmpty());
            return "edit-invoice";
        } catch (RuntimeException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
            return "redirect:/invoices";
        }
    }

    @PostMapping("/update/{id}")
    public String updateInvoice(@PathVariable Long id,
                                @ModelAttribute("invoice") Invoice invoice,
                                Model model,
                                RedirectAttributes redirect) {
        try {
            invoiceService.updateInvoice(id, invoice);
            redirect.addFlashAttribute("msg", "Invoice updated successfully.");
            return "redirect:/invoices/" + id;
        } catch (RuntimeException ex) {
            invoice.setId(id);
            if (invoice.getPatient() == null) {
                invoice.setPatient(new Patient());
            }
            fillFormModel(model, invoice);
            model.addAttribute("hasPayments", false);
            model.addAttribute("error", ex.getMessage());
            return "edit-invoice";
        }
    }

    // ---------------------------------------------------------------- delete

    @GetMapping("/delete/{id}")
    public String deleteInvoice(@PathVariable Long id, RedirectAttributes redirect) {
        try {
            invoiceService.deleteInvoice(id);
            redirect.addFlashAttribute("msgd", "Invoice deleted successfully.");
        } catch (RuntimeException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/invoices";
    }

    // --------------------------------------------------------------- details

    @GetMapping("/{id}")
    public String details(@PathVariable Long id, Model model, RedirectAttributes redirect) {
        try {
            Invoice invoice = invoiceService.getInvoiceById(id);
            model.addAttribute("invoice", invoice);
            model.addAttribute("payments", paymentService.getPaymentsByInvoice(id));
            return "invoice-details";
        } catch (RuntimeException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
            return "redirect:/invoices";
        }
    }

    // --------------------------------------------------------------- helpers

    private void fillFormModel(Model model, Invoice invoice) {
        model.addAttribute("invoice", invoice);
        model.addAttribute("patients", patientService.getAllPatient(null));
        model.addAttribute("statuses", InvoiceStatus.values());
    }
}
