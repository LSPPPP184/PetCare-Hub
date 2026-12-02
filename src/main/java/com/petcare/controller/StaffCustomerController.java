package com.petcare.controller;

import com.petcare.service.AccountService;
import com.petcare.service.CustomerDirectoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

/** Khu khách hàng chỉ đọc, dùng nguyên quyền STAFF/ADMIN của /staff/**. */
@Controller @RequiredArgsConstructor
@RequestMapping("/staff/customers")
public class StaffCustomerController {
    private final CustomerDirectoryService directory;
    private final AccountService accounts;

    @GetMapping String list(@RequestParam(required = false) String q, @RequestParam(required = false) String page,
                           @RequestParam(required = false) String size, Model model) {
        var result = directory.search(q, page, size);
        model.addAttribute("customers", result.customers()); model.addAttribute("q", result.query());
        return "account/customers";
    }
    @GetMapping("/{id}") String detail(@PathVariable Long id, Model model) {
        model.addAttribute("customer", accounts.customer(id));
        return "account/customer";
    }
}
