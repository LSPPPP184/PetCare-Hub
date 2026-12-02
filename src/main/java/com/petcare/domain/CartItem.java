package com.petcare.domain;

import com.petcare.domain.purchase.PurchasePolicies;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "cart_items", uniqueConstraints = @UniqueConstraint(columnNames = {"cart_id", "product_id"}))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class CartItem {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cart_id", nullable = false) private Cart cart;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false) private Product product;
    @Column(nullable = false) private int quantity;

    CartItem(Cart cart, Product product, int quantity) {
        this.cart = cart;
        this.product = product;
        this.quantity = PurchasePolicies.forProduct(product).cartQuantity(() -> quantity);
    }
    /**
     * Giả định giỏ cũ chỉ sai số lượng, còn mỗi dòng vẫn trỏ tới một cá thể Pet.
     * Chuẩn hóa thành 1 khi đọc để hiển thị và checkout an toàn, không ghi sửa dữ liệu cũ.
     * JPA truy cập trường trực tiếp; getter không làm entity bị thay đổi khi đọc giỏ.
     */
    public int getQuantity() { return PurchasePolicies.forProduct(product).cartQuantity(() -> quantity); }
    void changeQuantity(int quantity) {
        PurchasePolicies.forProduct(product).requireQuantityChange();
        this.quantity = quantity;
    }
}
