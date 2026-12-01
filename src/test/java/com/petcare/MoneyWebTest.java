package com.petcare;

import com.petcare.config.LoyaltyProperties;
import com.petcare.domain.*;
import com.petcare.domain.factory.ProductFactory;
import com.petcare.dto.ProductForm;
import com.petcare.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.*;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Kiểm tra HTML thật qua MVC và giữ nguyên giá trị tiền lưu, kể cả phần lẻ. */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:money_web;MODE=MSSQLServer;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc @ActiveProfiles("test") @Transactional @Import(MoneyWebTest.Time.class)
class MoneyWebTest {
    @TestConfiguration static class Time {
        @Bean @Primary Clock fixedClock() {
            return Clock.fixed(Instant.parse("2026-01-05T01:00:00Z"), ZoneId.of("Asia/Ho_Chi_Minh"));
        }
    }

    @Autowired MockMvc mvc;
    @Autowired ProductRepository products;
    @Autowired UserRepository users;
    @Autowired OrderRepository orders;
    @Autowired AppointmentRepository appointments;
    @Autowired SubscriptionRepository subscriptions;
    @Autowired LoyaltyAccountRepository accounts;
    @Autowired PointTransactionRepository transactions;
    @Autowired LoyaltyProperties loyalty;
    @Autowired jakarta.persistence.EntityManager entityManager;

    private User customer() { return users.findByEmail("customer@petcare.vn").orElseThrow(); }
    private User staff() { return users.findByEmail("staff@petcare.vn").orElseThrow(); }
    private Product product(ProductType type, String price) {
        var form = new ProductForm();
        form.setType(type); form.setName("Sản phẩm tiền có dấu " + type);
        form.setBasePrice(new BigDecimal(price)); form.setStockQuantity(10);
        form.setDurationMinutes(30); form.setDurationMonths(1); form.setIncludedUses(4);
        form.setPetSizeSurcharge(new BigDecimal("950.50"));
        return products.saveAndFlush(new ProductFactory().create(form));
    }
    private String page(String path, String role, String... expected) throws Exception {
        var actor = role.toLowerCase(java.util.Locale.ROOT) + "@petcare.vn";
        var html = mvc.perform(get(path).with(user(actor).roles(role)))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(html).contains(expected);
        var text = html.substring(html.indexOf("<main"), html.indexOf("</main>")).replaceAll("<[^>]+>", "");
        // Dấu .000 là nhóm nghìn hợp lệ; .00 chỉ bị cấm khi kết thúc một số tiền.
        assertThat(text).doesNotContain("VND", "₫").doesNotContainPattern("(?iuU)\\d\\s*đ\\b")
            .doesNotContainPattern("\\d+\\.\\d{2}\\s+VNĐ");
        return html;
    }
    private ResultActions customerPost(String path, String... parameters) throws Exception {
        var request = post(path).with(user(customer().getEmail()).roles("CUSTOMER")).with(csrf());
        for (int i = 0; i < parameters.length; i += 2) request.param(parameters[i], parameters[i + 1]);
        return mvc.perform(request);
    }

    /** Chọn đúng phần tử bằng thuộc tính ổn định, không tìm số tiền trên toàn HTML. */
    private String elementContent(String html, String tag, String attribute, String value) {
        var matcher = java.util.regex.Pattern.compile("(?s)<" + tag + "\\b(?=[^>]*\\s"
            + attribute + "=\"" + java.util.regex.Pattern.quote(value) + "\")[^>]*>(.*?)</" + tag + ">")
            .matcher(html);
        assertThat(matcher.find()).as("Phần tử %s[%s=%s]", tag, attribute, value).isTrue();
        var content = matcher.group(1);
        assertThat(matcher.find()).as("Chỉ có một phần tử %s[%s=%s]", tag, attribute, value).isFalse();
        return content;
    }

    private void assertNumericInput(String html, String name, String value) {
        var matcher = java.util.regex.Pattern.compile("<input\\b(?=[^>]*\\sname=\""
            + java.util.regex.Pattern.quote(name) + "\")[^>]*>").matcher(html);
        assertThat(matcher.find()).as("Input %s", name).isTrue();
        assertThat(matcher.group()).contains("type=\"number\"", "value=\"" + value + "\"", "step=\"0.01\"");
        assertThat(matcher.find()).as("Chỉ có một input %s", name).isFalse();
    }

    @Test void catalogCartCheckoutAndBothOrderViewsOnlyRoundForDisplay() throws Exception {
        var item = product(ProductType.ACCESSORY, "80000.49");
        page("/products", "CUSTOMER", "80.000 VNĐ");
        page("/products/" + item.getId(), "CUSTOMER", "80.000 VNĐ");
        customerPost("/cart/items", "productId", item.getId().toString(), "quantity", "1")
            .andExpect(redirectedUrl("/cart"));
        page("/cart", "CUSTOMER", "80.000 VNĐ", "0 VNĐ");
        page("/checkout", "CUSTOMER", "80.000 VNĐ");
        var result = customerPost("/checkout", "shippingAddress", "12 Nguyễn Trãi", "recipientPhone", "0901234567")
            .andExpect(status().is3xxRedirection()).andReturn();
        var path = result.getResponse().getRedirectedUrl();
        var id = Long.valueOf(path.substring("/orders/".length()));
        page(path, "CUSTOMER", "80.000 VNĐ");
        page("/orders", "CUSTOMER", "80.000 VNĐ");
        page("/staff/orders", "STAFF", "80.000 VNĐ");
        page("/staff/orders/" + id, "STAFF", "80.000 VNĐ");
        assertThat(orders.findById(id).orElseThrow().getFinalAmount()).isEqualByComparingTo("80000.49");
        assertThat(products.findById(item.getId()).orElseThrow().getBasePrice()).isEqualByComparingTo("80000.49");
    }

    @Test void surchargeAndNumericFormKeepTheirDifferentPurposes() throws Exception {
        var service = product(ProductType.GROOMING, "80000.00");
        var detail = page("/products/" + service.getId(), "CUSTOMER", "80.951 VNĐ");
        assertThat(elementContent(detail, "dd", "data-testid", "product-surcharge")).isEqualTo("951 VNĐ");
        var form = page("/staff/products/" + service.getId() + "/edit", "STAFF", "80.000 VNĐ", "951 VNĐ");
        assertNumericInput(form, "basePrice", "80000.00");
        assertNumericInput(form, "petSizeSurcharge", "950.50");
        assertThat(((GroomingService) service).getPetSizeSurcharge()).isEqualByComparingTo("950.50");
    }

    @Test void postingFractionalPricesPersistsDecimalsAndOnlyRoundsTheView() throws Exception {
        var service = product(ProductType.GROOMING, "1.00");
        var id = service.getId();
        mvc.perform(post("/staff/products/save").with(user("staff@petcare.vn").roles("STAFF")).with(csrf())
            .param("id", id.toString()).param("version", Long.toString(service.getVersion()))
            .param("type", "GROOMING").param("name", "Tắm tỉa giữ phần lẻ")
            .param("basePrice", "80000.75").param("petSizeSurcharge", "950.50").param("durationMinutes", "30"))
            .andExpect(redirectedUrl("/staff/products"));
        entityManager.flush();
        entityManager.clear();
        var saved = (GroomingService) products.findById(id).orElseThrow();
        assertThat(saved.getBasePrice()).isEqualByComparingTo("80000.75");
        assertThat(saved.getPetSizeSurcharge()).isEqualByComparingTo("950.50");
        assertThat(saved.calculatePrice()).isEqualByComparingTo("80951.25");
        assertThat(saved.getDetails()).containsEntry("Phụ phí kích thước", "950.50");
        var detail = page("/products/" + id, "CUSTOMER", "80.951 VNĐ");
        assertThat(elementContent(detail, "dd", "data-testid", "product-surcharge")).isEqualTo("951 VNĐ");
        var form = page("/staff/products/" + id + "/edit", "STAFF", "80.001 VNĐ");
        assertNumericInput(form, "basePrice", "80000.75");
        assertNumericInput(form, "petSizeSurcharge", "950.50");
    }

    @Test void revenueChartAndTableShowTheSameFullAmount() throws Exception {
        var item = product(ProductType.ACCESSORY, "1234567.50");
        var cart = new Cart(customer()); cart.add(item, 1);
        var order = Order.fromCart(cart, "Địa chỉ có dấu", "0901234567");
        order.recordCreatedAt(LocalDateTime.of(2026, 1, 1, 9, 0));
        order.confirm(); order.ship(); order.complete(); orders.saveAndFlush(order);
        page("/admin", "ADMIN", "1.234.568 VNĐ", "0 VNĐ");
        mvc.perform(get("/admin").with(user("admin@petcare.vn").roles("ADMIN")))
            .andExpect(content().string(org.hamcrest.Matchers.containsString("<span class=\"money pc-chart-value\">1.234.568 VNĐ</span>")))
            .andExpect(content().string(org.hamcrest.Matchers.containsString("<td class=\"money text-end\">1.234.568 VNĐ</td>")));
        assertThat(orders.findById(order.getId()).orElseThrow().getFinalAmount()).isEqualByComparingTo("1234567.50");
    }

    @Test void membershipFlashHistoryAndNegativeVoucherUseTheSameUnit() throws Exception {
        var account = new LoyaltyAccount(customer()); account.credit(500, loyalty); accounts.saveAndFlush(account);
        page("/membership", "CUSTOMER", "10.000 VNĐ");
        var redeemed = customerPost("/membership/redeem").andExpect(redirectedUrl("/membership"))
            .andExpect(flash().attribute("success", "Đã đổi 100 điểm lấy voucher 10.000 VNĐ.")).andReturn();
        var rendered = mvc.perform(get("/membership").with(user(customer().getEmail()).roles("CUSTOMER"))
            .flashAttrs(redeemed.getFlashMap())).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(elementContent(rendered, "p", "data-testid", "flash-success"))
            .isEqualTo("Đã đổi 100 điểm lấy voucher <span class=\"money\">10.000 VNĐ</span>.");
        var history = page("/membership", "CUSTOMER", "10.000 VNĐ");
        assertThat(elementContent(history, "td", "data-testid", "point-description"))
            .isEqualTo("Đổi 100 điểm lấy voucher <span class=\"money\">10.000 VNĐ</span> cho đơn kế tiếp");
        page("/admin/members/" + customer().getId(), "ADMIN", "10.000 VNĐ");
        assertThat(transactions.findByAccountIdOrderByCreatedAtDescIdDesc(account.getId()).getFirst().getDescription())
            .isEqualTo("Đổi 100 điểm lấy voucher 10.000 VNĐ cho đơn kế tiếp");
        var item = product(ProductType.ACCESSORY, "100000.00");
        customerPost("/cart/items", "productId", item.getId().toString(), "quantity", "1").andExpect(redirectedUrl("/cart"));
        page("/cart", "CUSTOMER", "3.000 VNĐ", "-10.000 VNĐ", "87.000 VNĐ");
        assertThat(account.getTotalPoints()).isEqualTo(500);
        assertThat(account.getCurrentPoints()).isEqualTo(400);
    }

    @Test void moneyInFlashAndHistoryDoesNotDisableHtmlEscaping() throws Exception {
        var account = accounts.saveAndFlush(new LoyaltyAccount(customer()));
        String text = "Ghi chú <script>alert(1)</script> & 10.000 VNĐ còn nguyên.";
        transactions.saveAndFlush(new PointTransaction(account, com.petcare.domain.loyalty.PointTransactionType.ADJUST,
            0, text, null, null, LocalDateTime.of(2026, 1, 5, 9, 0), "MONEY:ESCAPE"));
        var html = mvc.perform(get("/membership").with(user(customer().getEmail()).roles("CUSTOMER"))
            .flashAttr("success", text)).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        var escaped = "Ghi chú &lt;script&gt;alert(1)&lt;/script&gt; &amp; <span class=\"money\">10.000 VNĐ</span> còn nguyên.";
        assertThat(elementContent(html, "p", "data-testid", "flash-success")).isEqualTo(escaped);
        assertThat(elementContent(html, "td", "data-testid", "point-description")).isEqualTo(escaped);
        assertThat(html).doesNotContain("<script>alert(1)</script>");
        assertThat(transactions.findByAccountIdOrderByCreatedAtDescIdDesc(account.getId()).getFirst().getDescription())
            .isEqualTo(text);
    }

    @Test void serviceBookingAndPackageZeroAreFormattedWithoutChangingPrices() throws Exception {
        var service = (ServiceItem) product(ProductType.VET, "100000.50");
        String selection = "serviceId=" + service.getId() + "&staffId=" + staff().getId() + "&startTime=2026-01-06T09:00:00";
        page("/appointments/services", "CUSTOMER", "100.001 VNĐ");
        page("/appointments/slots?serviceId=" + service.getId() + "&date=2026-01-06", "CUSTOMER", "100.001 VNĐ");
        page("/appointments/confirm?" + selection, "CUSTOMER", "100.001 VNĐ");
        var booked = customerPost("/appointments", "serviceId", service.getId().toString(), "staffId", staff().getId().toString(),
            "startTime", "2026-01-06T09:00:00", "petName", "Bông", "petSpecies", "CAT")
            .andExpect(status().is3xxRedirection()).andReturn();
        var path = booked.getResponse().getRedirectedUrl();
        page(path, "CUSTOMER", "100.001 VNĐ");
        var id = Long.valueOf(path.substring("/appointments/".length()));
        assertThat(appointments.findById(id).orElseThrow().getFinalAmount()).isEqualByComparingTo("100000.50");
        var pack = (MonthlyCarePackage) product(ProductType.MONTHLY, "790000.00");
        pack.configureCoveredServices(List.of(service)); products.saveAndFlush(pack);
        subscriptions.saveAndFlush(Subscription.create(customer(), null, pack, LocalDate.of(2026, 1, 5), 1, "MONEY:PACKAGE"));
        page("/products/" + pack.getId(), "CUSTOMER", "790.000 VNĐ");
        page("/appointments/confirm?" + selection.replace("09:00", "10:00"), "CUSTOMER", "0 VNĐ", "dùng 1 lượt");
    }
}
