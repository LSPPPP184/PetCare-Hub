package com.petcare.domain;

import com.petcare.domain.purchase.*;
import com.petcare.domain.subscription.SubscriptionBenefits;
import jakarta.persistence.*;
import lombok.*;
import java.math.*;
import java.util.*;

@Entity
@Table(name = "order_items")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class OrderItem {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false) private Order order;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false) private Product product;
    @Column(nullable = false) private int quantity;
    @Column(nullable = false, precision = 19, scale = 2, updatable = false)
    private BigDecimal unitPrice;
    // Cột nullable để ddl-auto=update giữ nguyên dòng hàng cũ; không có setter chỉnh quyền lợi đã chốt.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "snapshot_package_id", updatable = false) private MonthlyCarePackage snapshotPackage;
    @Column(name = "snapshot_included_uses", updatable = false) private Integer snapshotIncludedUses;
    @Column(name = "snapshot_duration_months", updatable = false) private Integer snapshotDurationMonths;
    @ManyToMany @JoinTable(name = "order_item_snapshot_services", joinColumns = @JoinColumn(name = "order_item_id"),
        inverseJoinColumns = @JoinColumn(name = "service_id"))
    private Set<ServiceItem> snapshotServices = new HashSet<>();

    /** Chặn số lượng Pet khác 1 ngay tại domain; bản chụp đơn lịch sử không bị chuẩn hóa lại. */
    OrderItem(Order order, Product product, int quantity) {
        PurchasePolicies.forProduct(product).validate(product, quantity);
        this.order = order;
        this.product = product;
        this.quantity = quantity;
        this.unitPrice = money(product.calculatePrice());
        product.subscriptionPackage().map(SubscriptionBenefits::capture).ifPresent(benefits -> {
            snapshotPackage = benefits.carePackage();
            snapshotIncludedUses = benefits.includedUses();
            snapshotDurationMonths = benefits.durationMonths();
            snapshotServices.addAll(benefits.coveredServices());
        });
    }
    public Set<ServiceItem> getSnapshotServices() { return Collections.unmodifiableSet(snapshotServices); }

    public Optional<SubscriptionBenefits> subscriptionBenefits() {
        if (snapshotPackage != null)
            return Optional.of(new SubscriptionBenefits(snapshotPackage, snapshotIncludedUses,
                snapshotDurationMonths, snapshotServices));
        return product.subscriptionPackage().map(SubscriptionBenefits::capture);
    }
    static BigDecimal money(BigDecimal value) {
        if (value == null || value.signum() < 0) throw new PurchaseException("Số tiền không hợp lệ.");
        try {
            var result = value.setScale(2, RoundingMode.UNNECESSARY);
            if (result.precision() > 19) throw new PurchaseException("Số tiền vượt giới hạn lưu trữ.");
            return result;
        } catch (ArithmeticException ex) { throw new PurchaseException("Số tiền chỉ được có tối đa hai chữ số thập phân."); }
    }
    /**
     * Giữ phép nhân và số tiền lịch sử, kể cả dòng Pet cũ có số lượng sai.
     * Không áp lại kiểm tra tạo mới khi đọc dòng Pet; tổng/giảm giá đã lưu không bị sửa.
     */
    public BigDecimal getLineTotal() {
        var total = unitPrice.multiply(BigDecimal.valueOf(quantity));
        return PurchasePolicies.forProduct(product).isIndividual() ? total : money(total);
    }
}
