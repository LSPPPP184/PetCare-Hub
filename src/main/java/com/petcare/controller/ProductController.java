package com.petcare.controller;
import com.petcare.service.ProductService;
import com.petcare.dto.*;
import com.petcare.domain.*;
import lombok.RequiredArgsConstructor;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import java.util.*;
@Controller @RequiredArgsConstructor public class ProductController  {
    private final ProductService service;
    private final com.petcare.service.CommerceService commerce;
    private static final Map<ProductType,List<String>> FIELDS=Map.of(ProductType.PET,List.of("species","breed","ageMonths","gender","size","healthNote","status"),ProductType.ACCESSORY,List.of("brand","stockQuantity","category"),ProductType.GROOMING,List.of("durationMinutes","petSizeSurcharge"),ProductType.VET,List.of("durationMinutes","doctorName"),ProductType.MONTHLY,List.of("durationMinutes","durationMonths","includedUses","includedServices"));
    @ModelAttribute("types") ProductType[] types() {
        return ProductType.values();
    }
    @ModelAttribute("speciesOptions") Species[] species() {
        return Species.values();
    }
    @ModelAttribute("statusOptions") PetStatus[] statuses() {
        return PetStatus.values();
    }
    @GetMapping("/products") String catalog(@RequestParam(defaultValue="") String group,@RequestParam(defaultValue="") String q,@RequestParam(defaultValue="0") @jakarta.validation.constraints.Min(0) @jakarta.validation.constraints.Max(10000) int page,@RequestParam(defaultValue="false") boolean descending,Model m) {
        m.addAttribute("products",service.search(group,q,page,descending,false));
        return "products/list";
    }
    @GetMapping("/products/{id}") String detail(@PathVariable Long id,Model m) {
        var product = service.detail(id);
        m.addAttribute("product", product);
        m.addAttribute("alreadyInCart", product.individual() && product.isPurchasable() && commerce.isInCurrentCart(id));
        return "products/detail";
    }
    @GetMapping("/staff/products") String manage(@RequestParam(defaultValue="") String group,@RequestParam(defaultValue="") String q,@RequestParam(defaultValue="0") @jakarta.validation.constraints.Min(0) @jakarta.validation.constraints.Max(10000) int page,@RequestParam(defaultValue="false") boolean descending,@RequestParam(defaultValue="ACTIVE") String status,Model m) {
        m.addAttribute("products",service.searchManagement(group,q,page,descending,status));
        m.addAttribute("visibility",ProductVisibility.parse(status));
        m.addAttribute("visibilityOptions",ProductVisibility.values());
        m.addAttribute("hiddenCount",service.hiddenCount());
        m.addAttribute("staff",true);
        return "products/list";
    }
    @GetMapping("/staff/products/new") String create(@RequestParam(defaultValue="PET") ProductType type,Model m) {
        var f=new ProductForm();
        f.setProfile(new PetProfileForm());
        f.setType(type);
        m.addAttribute("form",f);
        m.addAttribute("fields",FIELDS.get(type));
        m.addAttribute("bookableServices", service.bookableServices());
        return "products/form";
    }
    @GetMapping("/staff/products/{id}/edit") String edit(@PathVariable Long id,Model m) {
        var f=service.form(id);
        m.addAttribute("form",f);
        m.addAttribute("fields",FIELDS.get(f.getType()));
        m.addAttribute("id",id);
        m.addAttribute("bookableServices", service.bookableServices());
        return "products/form";
    }
    @PostMapping("/staff/products/save") String save(@RequestParam(required=false) Long id,@Valid @ModelAttribute("form") ProductForm f,BindingResult errors,Model m) {
        if(!errors.hasErrors()) {
            try {
                service.save(id,f);
            } catch(ProductVersionConflictException ex) {
                errors.reject("product.version.conflict",ex.getMessage());
            } catch(com.petcare.domain.appointment.AppointmentException ex) {
                errors.reject("product.services.invalid", ex.getMessage());
            }
        }
        if(errors.hasErrors()) {
            if (f.getProfile() == null) f.setProfile(new PetProfileForm());
            m.addAttribute("id",id);
            m.addAttribute("bookableServices", service.bookableServices());
            m.addAttribute("fields", f.getType() == null ? List.of() : FIELDS.getOrDefault(f.getType(), List.of()));
            return "products/form";
        }
        return "redirect:/staff/products";
    }
    @GetMapping("/staff/products/{id}") String managementDetail(@PathVariable Long id, Model m) {
        m.addAttribute("product", service.managementDetail(id));
        return "products/detail";
    }
    @PostMapping("/staff/products/{id}/hide") String hide(@PathVariable Long id, @RequestParam long version,
            org.springframework.web.servlet.mvc.support.RedirectAttributes flash) {
        flash.addFlashAttribute("success", service.hide(id, version));
        return "redirect:/staff/products";
    }
    @PostMapping("/staff/products/{id}/show") String show(@PathVariable Long id, @RequestParam long version,
            org.springframework.web.servlet.mvc.support.RedirectAttributes flash) {
        flash.addFlashAttribute("success", service.show(id, version));
        return "redirect:/staff/products?status=HIDDEN";
    }
    @GetMapping("/admin/products/{id}/delete") String confirmDelete(@PathVariable Long id, Model m) {
        m.addAttribute("product", service.deletionConfirmation(id));
        return "products/delete";
    }
    @PostMapping("/admin/products/{id}/delete") String delete(@PathVariable Long id, @RequestParam long version,
            org.springframework.web.servlet.mvc.support.RedirectAttributes flash) {
        service.delete(id, version);
        flash.addFlashAttribute("success", "Đã xóa vĩnh viễn sản phẩm.");
        return "redirect:/staff/products?status=ALL";
    }
}
