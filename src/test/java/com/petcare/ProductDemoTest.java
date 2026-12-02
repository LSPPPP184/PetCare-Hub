package com.petcare;

import com.petcare.config.ProductDemoSeeder;
import com.petcare.domain.Product;
import com.petcare.domain.ProductType;
import com.petcare.repository.ProductRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:product_demo_test;MODE=MSSQLServer;DB_CLOSE_DELAY=-1")
@ActiveProfiles({"test", "demo"})
class ProductDemoTest {
    @Autowired ProductRepository repository;
    @Autowired ProductDemoSeeder seeder;
    @Autowired com.petcare.config.ProductLifecycleDemoSeeder lifecycleSeeder;

    @Test void seedsExpectedCountsAndDoesNotDuplicate() {
        var products = repository.findAll();
        // Vòng đời bổ sung 3 sản phẩm ẩn và 1 mẫu xóa, giữ nguyên 27 sản phẩm trước đó.
        assertThat(products).hasSize(31);
        assertThat(products).filteredOn(p -> p.getType() == ProductType.PET).hasSize(15);
        assertThat(products).filteredOn(p -> p.getType() == ProductType.ACCESSORY).hasSize(10);
        assertThat(products).filteredOn(p -> p.getType() == ProductType.GROOMING).hasSize(3);
        assertThat(products).filteredOn(p -> p.getType() == ProductType.VET).hasSize(2);
        assertThat(products).filteredOn(p -> p.getType() == ProductType.MONTHLY).hasSize(1);
        seeder.run();
        lifecycleSeeder.seed(); lifecycleSeeder.seed();
        assertThat(products).filteredOn(p -> !p.isActive()).extracting(Product::getName)
            .contains("Mèo Mướp tạm ẩn", "Vòng cổ tạm ẩn", "Tắm thảo dược tạm ẩn");
        assertThat(repository.findAll()).extracting(Product::getId)
            .containsExactlyInAnyOrderElementsOf(products.stream().map(Product::getId).toList());
    }
}
