package com.petcare;

import com.petcare.domain.*;
import com.petcare.domain.factory.ProductFactory;
import com.petcare.domain.order.OrderStatus;
import com.petcare.repository.*;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import static org.assertj.core.api.Assertions.*;

/** Khởi tạo bảng cũ bằng SQL trước Hibernate, kiểm tra update thêm cột mà không phá đơn cũ. */
@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:order_phone_schema;MODE=MSSQLServer;DB_CLOSE_DELAY=-1",
    "spring.jpa.hibernate.ddl-auto=update",
    "spring.sql.init.mode=always",
    "spring.sql.init.schema-locations=classpath:schema/orders-before-recipient-phone.sql"
})
@ActiveProfiles("test")
class OrderPhoneSchemaTest {
    @Autowired OrderRepository orders;
    @Autowired UserRepository users;
    @Autowired ProductRepository products;
    @Autowired EntityManager em;
    @Autowired JdbcTemplate jdbc;

    @Test @Transactional
    void startupAddsNullableColumnAndPreservesLegacyOrderAlongsideNewOrders() {
        assertThat(jdbc.queryForObject("""
            select is_nullable from information_schema.columns
            where table_name = 'ORDERS' and column_name = 'RECIPIENT_PHONE'
            """, String.class)).isEqualTo("YES");
        assertThat(jdbc.queryForObject("""
            select character_maximum_length from information_schema.columns
            where table_name = 'ORDERS' and column_name = 'RECIPIENT_PHONE'
            """, Integer.class)).isEqualTo(20);
        var legacy = orders.findById(9201L).orElseThrow();
        assertThat(legacy.getRecipientPhone()).isNull();
        assertThat(legacy.getShippingAddress()).isEqualTo("12 Nguyễn Trãi, Thành phố Hồ Chí Minh");
        assertThat(legacy.getFinalAmount()).isEqualByComparingTo("80000.49");
        assertThat(legacy.getStateName()).isEqualTo(OrderStatus.PENDING);
        assertThat(legacy.getCustomer().getFullName()).isEqualTo("Khách lịch sử");
        legacy.cancel(); orders.flush(); em.clear();
        assertThat(orders.findById(9201L).orElseThrow().getStateName()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(orders.findById(9201L).orElseThrow().getRecipientPhone()).isNull();

        var cart = new Cart(users.findById(9101L).orElseThrow());
        var product = ProductFactoryTest.form(ProductType.ACCESSORY, "Phụ kiện mới", "100");
        product.setStockQuantity(5);
        cart.add(products.saveAndFlush(new ProductFactory().create(product)), 1);
        var current = orders.saveAndFlush(Order.fromCart(cart, "Địa chỉ mới", "  +84  901 234 567  "));
        var id = current.getId(); em.clear();
        assertThat(orders.findById(id).orElseThrow().getRecipientPhone()).isEqualTo("+84 901 234 567");
        assertThat(orders.count()).isEqualTo(2);
    }
}
