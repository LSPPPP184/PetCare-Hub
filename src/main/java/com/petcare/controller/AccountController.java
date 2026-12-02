package com.petcare.controller;

import com.petcare.dto.AccountForm;
import com.petcare.service.AccountService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Trang hồ sơ chỉ bind DTO được phép, tuyệt đối không nhận ID tài khoản cần sửa. */
@Controller @RequiredArgsConstructor
public class AccountController {
    private final AccountService accounts;

    @InitBinder("accountForm")
    void profileFields(WebDataBinder binder) {
        binder.setAllowedFields("fullName", "phone", "street", "ward", "district", "city", "profileRevision");
    }
    @GetMapping("/account") String account(Model model) {
        var account = accounts.mine();
        model.addAttribute("account", account);
        model.addAttribute("accountForm", AccountForm.from(account));
        return "account/profile";
    }
    @PostMapping("/account") String save(@Valid @ModelAttribute AccountForm accountForm, BindingResult errors,
                                        Model model, RedirectAttributes flash) {
        if (errors.hasErrors()) {
            model.addAttribute("account", accounts.mine());
            return "account/profile";
        }
        accounts.updateMine(accountForm);
        flash.addFlashAttribute("success", "Đã lưu thay đổi hồ sơ.");
        return "redirect:/account";
    }
}
