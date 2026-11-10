package com.vgnit.medical.controller;

import java.util.Map;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.vgnit.medical.entity.ServiceItem;
import com.vgnit.medical.repository.ServiceItemRepository;

/** CRUD for the Transport, Sports and Representative sidebar modules. */
@Controller
@RequestMapping("/admin/{cat:transport|sports|representative}")
public class ServiceItemController {

    // title, name label, detail label
    private static final Map<String, String[]> META = Map.of(
            "transport", new String[] { "Transport", "Vehicle / Ambulance", "Plate number / Driver" },
            "sports", new String[] { "Sports", "Activity / Facility", "Schedule / Location" },
            "representative", new String[] { "Representative", "Representative name", "Company" });

    private final ServiceItemRepository repository;

    public ServiceItemController(ServiceItemRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    public String list(@PathVariable("cat") String cat, Model model) {
        meta(cat, model);
        model.addAttribute("items", repository.findByCategoryOrderByIdDesc(cat));
        return "service-list";
    }

    @GetMapping("/add")
    public String add(@PathVariable("cat") String cat, Model model) {
        meta(cat, model);
        ServiceItem item = new ServiceItem();
        item.setCategory(cat);
        model.addAttribute("item", item);
        model.addAttribute("editing", false);
        return "service-form";
    }

    @PostMapping("/save")
    public String save(@PathVariable("cat") String cat, @ModelAttribute("item") ServiceItem item,
                       RedirectAttributes redirect) {
        item.setId(null);
        item.setCategory(cat);
        repository.save(item);
        redirect.addFlashAttribute("msg", "Record saved successfully.");
        return "redirect:/admin/" + cat;
    }

    @GetMapping("/edit/{id}")
    public String edit(@PathVariable("cat") String cat, @PathVariable("id") Long id, Model model,
                       RedirectAttributes redirect) {
        ServiceItem item = repository.findById(id).orElse(null);
        if (item == null || !cat.equals(item.getCategory())) {
            redirect.addFlashAttribute("error", "Record not found.");
            return "redirect:/admin/" + cat;
        }
        meta(cat, model);
        model.addAttribute("item", item);
        model.addAttribute("editing", true);
        return "service-form";
    }

    @PostMapping("/update/{id}")
    public String update(@PathVariable("cat") String cat, @PathVariable("id") Long id,
                         @ModelAttribute("item") ServiceItem item, RedirectAttributes redirect) {
        item.setId(id);
        item.setCategory(cat);
        repository.save(item);
        redirect.addFlashAttribute("msgu", "Record updated successfully.");
        return "redirect:/admin/" + cat;
    }

    @GetMapping("/delete/{id}")
    public String delete(@PathVariable("cat") String cat, @PathVariable("id") Long id,
                         RedirectAttributes redirect) {
        repository.findById(id).filter(i -> cat.equals(i.getCategory())).ifPresent(repository::delete);
        redirect.addFlashAttribute("msgd", "Record deleted successfully.");
        return "redirect:/admin/" + cat;
    }

    private void meta(String cat, Model model) {
        String[] m = META.get(cat);
        model.addAttribute("category", cat);
        model.addAttribute("title", m[0]);
        model.addAttribute("nameLabel", m[1]);
        model.addAttribute("detailLabel", m[2]);
    }
}
