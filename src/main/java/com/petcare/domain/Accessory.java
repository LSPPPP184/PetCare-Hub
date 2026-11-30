package com.petcare.domain;
import jakarta.persistence.*;
import lombok.Getter;
import java.math.BigDecimal;
import com.petcare.dto.ProductForm;

@Entity @Table(name="accessory_products") @Getter public class Accessory extends Product  {
    private String brand;
    private Integer stockQuantity;
    private String category;
    @Override public BigDecimal calculatePrice() {
        return basePrice;
    }
    @Override public java.util.Map<String,String> getDetails() {
        var details=super.getDetails();
        details.put("Thương hiệu",String.valueOf(brand));
        details.put("Tồn kho",String.valueOf(stockQuantity));
        details.put("Nhóm phụ kiện",String.valueOf(category));
        return details;
    }
    @Override public String getCategory() {
        return "ACCESSORY";
    }
    @Override public ProductType getType() {
        return ProductType.ACCESSORY;
    }
    @Override public void update(ProductForm f) {
        updateCatalog(f);
        stockQuantity=f.getStockQuantity();
    }

    @Override public void updateCatalog(ProductForm f) {
        super.update(f);
        brand=f.getBrand();
        category=f.getCategory();
    }
    @Override public ProductForm toForm() {
        var f=super.toForm();
        f.setBrand(brand);
        f.setStockQuantity(stockQuantity);
        f.setCategory(category);
        return f;
    }
}
