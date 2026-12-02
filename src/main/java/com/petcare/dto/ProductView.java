package com.petcare.dto;
import java.math.BigDecimal;
import com.petcare.domain.Product;
import com.petcare.config.MoneyFormatter;
public record ProductView(Long id,String name,String description,String imageUrl,BigDecimal price,String category,boolean active,java.util.Map<String,String> details,String purchaseProblem,boolean appointmentService,boolean packageSuspended,long version,boolean individual) {
    public boolean isPurchasable() { return purchaseProblem == null; }
    public boolean isImageAvailable() {
        return imageUrl != null && !imageUrl.isEmpty() && ProductForm.isAllowedImageUrl(imageUrl);
    }
    public static ProductView summary(Product p) { return create(p, java.util.Map.of()); }
    /** Chỉ bản sao dành cho giao diện được định dạng; chi tiết thô của domain giữ nguyên. */
    public static ProductView from(Product p) {
        var details = new java.util.LinkedHashMap<>(p.getDetails());
        details.computeIfPresent("Phụ phí kích thước", (label, value) -> MoneyFormatter.format(new BigDecimal(value)));
        return create(p, details);
    }
    private static ProductView create(Product p, java.util.Map<String,String> details) {
        return new ProductView(p.getId(),p.getName(),p.getDescription(),p.getImageUrl(),p.calculatePrice(),p.getCategory(),p.isActive(),details,PurchaseAvailability.problem(p,1),com.petcare.domain.appointment.AppointmentServices.supports(p),
            p.subscriptionPackage().map(pack -> !com.petcare.domain.subscription.PackageCoverage.isValid(pack.getCoveredServices())).orElse(false), p.getVersion(),
            com.petcare.domain.purchase.PurchasePolicies.forProduct(p).isIndividual());
    }
}
