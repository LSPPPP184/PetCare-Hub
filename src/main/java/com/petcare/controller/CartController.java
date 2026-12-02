package com.petcare.controller;

import com.petcare.dto.CheckoutForm;
import com.petcare.dto.QuantityForm;
import com.petcare.service.CommerceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller @RequiredArgsConstructor
public class CartController {
    private final CommerceService service;
    private final com.petcare.service.LoyaltyPricingService pricing;

    private void cartModel(Model model) {
        var cart = service.cart();
        model.addAttribute("cart", cart);
        model.addAttribute("quote", pricing.preview(cart.total(), true));
    }

    @GetMapping("/cart") String cart(Model model) {
        cartModel(model);
        return "commerce/cart";
    }
    @PostMapping("/cart/items") String add(@RequestParam Long productId, @Valid @ModelAttribute QuantityForm form,
            BindingResult errors, RedirectAttributes flash) {
        service.addItem(productId, () -> quantityValue(form, errors));
        flash.addFlashAttribute("success", "Đã thêm sản phẩm vào giỏ hàng.");
        return "redirect:/cart";
    }
    @PostMapping("/cart/items/{id}/quantity") String quantity(@PathVariable Long id, @Valid @ModelAttribute QuantityForm form,
            BindingResult errors, RedirectAttributes flash) {
        service.setQuantity(id, () -> quantityValue(form, errors));
        flash.addFlashAttribute("success", "Đã cập nhật số lượng.");
        return "redirect:/cart";
    }
    /** Trì hoãn báo lỗi form để policy Pet không phụ thuộc vào tham số số lượng. */
    private int quantityValue(QuantityForm form, BindingResult errors) {
        if (errors.hasErrors()) throw new com.petcare.domain.purchase.PurchaseException(CommerceExceptionHandler.INVALID_INPUT_MESSAGE);
        return form.getQuantity();
    }
    @PostMapping("/cart/items/{id}/remove") String remove(@PathVariable Long id, RedirectAttributes flash) {
        service.removeItem(id);
        flash.addFlashAttribute("success", "Đã xóa sản phẩm khỏi giỏ hàng.");
        return "redirect:/cart";
    }
    @GetMapping("/checkout") String checkout(Model model) {
        model.addAttribute("checkoutForm", service.checkoutForm());
        cartModel(model);
        return "commerce/checkout";
    }
    @PostMapping("/cart/remove-hidden") String removeHidden(org.springframework.web.servlet.mvc.support.RedirectAttributes flash) {
        service.removeHiddenItems();
        flash.addFlashAttribute("success", "Đã gỡ các sản phẩm không còn bán khỏi giỏ hàng.");
        return "redirect:/cart";
    }
    @PostMapping("/checkout") String place(@Valid @ModelAttribute CheckoutForm checkoutForm,
            BindingResult errors, Model model, RedirectAttributes flash) {
        if (errors.hasErrors()) {
            cartModel(model);
            return "commerce/checkout";
        }
        Long id = service.placeOrder(checkoutForm.getShippingAddress(), checkoutForm.getRecipientPhone());
        flash.addFlashAttribute("success", "Đặt hàng thành công. Đơn hàng đang chờ xác nhận.");
        return "redirect:/orders/" + id;
    }
}
