package com.vgnit.medical.controller;

import java.security.Principal;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.vgnit.medical.entity.User;
import com.vgnit.medical.repository.UserRepository;

/** "My Profile" page from the header menu: shows the account and lets the admin change the password. */
@Controller
@RequestMapping("/admin")
public class ProfileController {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public ProfileController(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @GetMapping("/profile")
    public String profile(Principal principal, Model model) {
        User account = userRepository.findByEmail(principal.getName());
        model.addAttribute("account", account);
        return "profile";
    }

    @PostMapping("/profile/password")
    public String changePassword(@RequestParam("currentPassword") String currentPassword,
                                 @RequestParam("newPassword") String newPassword,
                                 @RequestParam("confirmPassword") String confirmPassword,
                                 Principal principal,
                                 RedirectAttributes redirect) {
        User account = userRepository.findByEmail(principal.getName());

        if (account == null || !passwordEncoder.matches(currentPassword, account.getPassword())) {
            redirect.addFlashAttribute("error", "Current password is incorrect.");
        } else if (newPassword == null || newPassword.length() < 6) {
            redirect.addFlashAttribute("error", "New password must be at least 6 characters long.");
        } else if (!newPassword.equals(confirmPassword)) {
            redirect.addFlashAttribute("error", "New password and confirmation do not match.");
        } else {
            account.setPassword(passwordEncoder.encode(newPassword));
            userRepository.save(account);
            redirect.addFlashAttribute("msg", "Password changed successfully.");
        }
        return "redirect:/admin/profile";
    }
}
