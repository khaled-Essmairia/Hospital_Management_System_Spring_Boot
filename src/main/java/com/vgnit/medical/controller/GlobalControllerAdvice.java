package com.vgnit.medical.controller;

import java.security.Principal;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.ui.Model;

import jakarta.servlet.http.HttpServletRequest;

/**
 * Adds the data that the shared header / sidebar needs to EVERY admin page.
 * Before this, only the handlers that took a Principal had a "user" in the
 * model, so the header broke (or the sidebar looked different) on the rest.
 */
@ControllerAdvice
public class GlobalControllerAdvice {

    @Autowired
    private UserDetailsService userDetailsService;

    @ModelAttribute
    public void addCommonAttributes(Model model, Principal principal, HttpServletRequest request) {
        String uri = request.getRequestURI();
        String ctx = request.getContextPath();
        if (ctx != null && !ctx.isEmpty() && uri.startsWith(ctx)) {
            uri = uri.substring(ctx.length());
        }

        // Only for the authenticated back-office pages (never for /registration etc.)
        boolean backOffice = uri.startsWith("/admin") || uri.startsWith("/invoices") || uri.startsWith("/payments");
        if (!backOffice) {
            return;
        }

        if (principal != null && !model.containsAttribute("user")) {
            try {
                UserDetails details = userDetailsService.loadUserByUsername(principal.getName());
                model.addAttribute("user", details);
            } catch (Exception ignored) {
                // header falls back to "Admin"
            }
        }
        model.addAttribute("activePage", resolveActivePage(uri));
    }

    /** Maps the current URL to the sidebar entry that must be highlighted. */
    static String resolveActivePage(String uri) {
        String u = uri.toLowerCase();
        boolean add = u.contains("/add-") || u.endsWith("/add");
        String s = add ? "-add" : "-list";

        if (u.startsWith("/invoices")) return "invoice" + s;
        if (u.startsWith("/payments")) return "payment" + s;
        if (u.contains("/admin/index") || u.contains("admin-page")) return "dashboard";
        if (u.contains("/admin/profile")) return "profile";
        if (u.contains("total-report")) return "totalreport";
        if (u.contains("/admin/transport")) return "transport" + s;
        if (u.contains("/admin/sports")) return "sports" + s;
        if (u.contains("/admin/representative")) return "representative" + s;
        if (u.contains("patient-wise-report") || u.contains("preportlist") || u.contains("/getpt/")) return "preport" + s;
        if (u.contains("doctor-wise-report") || u.contains("dreportlist") || u.contains("/getdt/")
                || u.contains("filterbydate")) return "dreport" + s;
        if (u.contains("doctor")) return "doctor" + s;
        if (u.contains("patient")) return "patient" + s;
        if (u.contains("dept") || u.contains("department")) return "department" + s;
        if (u.contains("schedule")) return "schedule" + s;
        if (u.contains("appointment")) return "appointment" + s;
        if (u.contains("emp")) return "emp" + s;
        if (u.contains("nur")) return "nur" + s;
        if (u.contains("phar")) return "phar" + s;
        if (u.contains("bed")) return "bed" + s;
        if (u.contains("notice")) return "notice" + s;
        return "";
    }
}
