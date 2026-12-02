package com.petcare.config;

import com.petcare.domain.*;
import com.petcare.domain.factory.ProductFactory;
import com.petcare.dto.ProductForm;
import com.petcare.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;

/** Bổ sung mẫu vòng đời bằng khóa ổn định; không đặt lại trạng thái người dùng đã sửa. */
@Component @Profile("demo") @RequiredArgsConstructor
public class ProductLifecycleDemoSeeder {
    private final ProductRepository products;
    private final ProductFactory factory;
    @Transactional public void seed() {
        add("PET", ProductType.PET, "Mèo Mướp tạm ẩn", true);
        add("ACCESSORY", ProductType.ACCESSORY, "Vòng cổ tạm ẩn", true);
        add("SERVICE", ProductType.GROOMING, "Tắm thảo dược tạm ẩn", true);
        add("DELETE", ProductType.ACCESSORY, "Đồ chơi mẫu để thử xóa", false);
    }
    private void add(String key, ProductType type, String name, boolean hidden) {
        String seedKey = "DEMO:LIFECYCLE:" + key;
        if (products.findBySeedKey(seedKey).isPresent()) return;
        var form = new ProductForm();
        form.setType(type); form.setName(name); form.setBasePrice(new BigDecimal("80000"));
        form.setDescription("Dữ liệu minh họa ẩn, hiển thị lại và xóa sản phẩm.");
        form.setSpecies(Species.CAT); form.setStockQuantity(7); form.setDurationMinutes(30);
        var product = factory.create(form);
        product.assignSeedKey(seedKey);
        if (hidden) product.hide();
        products.save(product);
    }
}
