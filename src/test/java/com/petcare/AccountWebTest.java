package com.petcare;

import com.petcare.config.LoyaltyProperties;
import com.petcare.domain.*;
import com.petcare.domain.factory.ProductFactory;
import com.petcare.domain.loyalty.MembershipTier;
import com.petcare.dto.*;
import com.petcare.repository.*;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.util.HtmlUtils;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Pattern;
import static org.assertj.core.api.Assertions.*;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Kiểm thử HTML thật và dữ liệu đọc lại, không sửa kỳ vọng phân quyền của các tính năng cũ. */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:account_web;MODE=MSSQLServer;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc @ActiveProfiles("test") @Transactional
class AccountWebTest {
    @Autowired MockMvc mvc;
    @Autowired UserRepository users;
    @Autowired LoyaltyAccountRepository loyalty;
    @Autowired LoyaltyProperties properties;
    @Autowired ProductRepository products;
    @Autowired OrderRepository orders;
    @Autowired EntityManager em;
    private Long customerId;
    private Long otherId;

    @BeforeEach void customers() {
        customerId = users.saveAndFlush(new User("Nguyễn Văn Đạt", "account-a@test.vn", "unchanged-hash", "0901234567", Role.CUSTOMER)).getId();
        otherId = users.saveAndFlush(new User("Khách khác", "account-b@test.vn", "other-hash", null, Role.CUSTOMER)).getId();
    }
    private MockHttpServletRequestBuilder save(String email, String role, long revision) {
        return post("/account").with(user(email).roles(role)).with(csrf()).param("profileRevision", Long.toString(revision));
    }
    private MockHttpServletRequestBuilder complete(long revision) {
        return save("account-a@test.vn", "CUSTOMER", revision).param("fullName", "  Nguyễn Văn Đạt  ")
            .param("phone", "  +84  901 234 567  ").param("street", "  12 Nguyễn Trãi  ")
            .param("ward", " Phường Hạ Đình ").param("district", " Quận Thanh Xuân ").param("city", " Thành phố Hà Nội ");
    }
    private User reload(Long id) { em.flush(); em.clear(); return users.findById(id).orElseThrow(); }
    private String html(MockHttpServletRequestBuilder request) throws Exception {
        return mvc.perform(request).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
    }

    private String header(String html) {
        var matcher = Pattern.compile("<header\\b[^>]*>(.*?)</header>", Pattern.DOTALL).matcher(html);
        assertThat(matcher.find()).isTrue();
        return matcher.group(1);
    }

    private Map<String, String> accountLink(String header, String contextPath, String name, boolean current) {
        var matcher = Pattern.compile("<a\\b([^>]*)>(.*?)</a>", Pattern.DOTALL).matcher(header);
        var links = new java.util.ArrayList<Map<String, String>>();
        while (matcher.find()) {
            var attributes = new HashMap<String, String>();
            var pairs = Pattern.compile("([\\w:-]+)=\"([^\"]*)\"").matcher(matcher.group(1));
            while (pairs.find()) attributes.put(pairs.group(1), HtmlUtils.htmlUnescape(pairs.group(2)));
            if ((contextPath + "/account").equals(attributes.get("href"))) {
                attributes.put("text", HtmlUtils.htmlUnescape(matcher.group(2)));
                links.add(attributes);
            }
        }
        assertThat(links).hasSize(1);
        var link = links.getFirst();
        assertThat(link).containsEntry("text", name).containsEntry("title", name)
            .containsEntry("aria-label", "Tài khoản của tôi: " + name);
        assertThat(link.get("class").split("\\s+")).contains("pc-account-link");
        assertThat(header).doesNotContain(">Tài khoản của tôi</a>");
        if (current) {
            assertThat(link).containsEntry("aria-current", "page");
            assertThat(link.get("class").split("\\s+")).contains("pc-nav-current");
        } else {
            assertThat(link).doesNotContainKey("aria-current");
            assertThat(link.get("class").split("\\s+")).doesNotContain("pc-nav-current");
        }
        return link;
    }

    @ParameterizedTest @ValueSource(strings = {"/account", "/account/anything", "/staff/customers", "/staff/customers/1",
        "/staff/orders", "/staff/appointments", "/admin", "/admin/members", "/admin/anything"})
    void guestsAreRedirectedToLoginIncludingExistingRestrictedRoutes(String path) throws Exception {
        mvc.perform(get(path)).andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("http://localhost/login"));
    }
    @ParameterizedTest @ValueSource(strings = {"CUSTOMER", "STAFF", "ADMIN"})
    void allRolesSeeAndEditOnlyOwnAccountEvenWhenAnotherIdIsSubmitted(String role) throws Exception {
        String email = role.toLowerCase() + "@petcare.vn";
        var original = users.findByEmail(email).orElseThrow();
        Long id = original.getId(); String password = original.getPassword(); var createdAt = original.getCreatedAt();
        var page = html(get("/account").with(user(email).roles(role)).param("id", otherId.toString()));
        assertThat(page).contains(email, "Tài khoản của tôi", "Thông tin tài khoản");
        assertThat(page).doesNotContain("name=\"id\"", "name=\"email\"", "name=\"role\"", "name=\"password\"");
        assertThat(page.contains("Hạng thẻ thành viên")).isEqualTo(role.equals("CUSTOMER"));
        mvc.perform(save(email, role, 0).param("fullName", "Hồ sơ của chính tôi").param("id", otherId.toString())
                .param("role", "ADMIN").param("email", "stolen@test.vn").param("password", "stolen")
                .param("points", "999999").param("tier", "PLATINUM"))
            .andExpect(redirectedUrl("/account"));
        var updated = reload(id);
        assertThat(updated.getFullName()).isEqualTo("Hồ sơ của chính tôi");
        assertThat(updated.getEmail()).isEqualTo(email);
        assertThat(updated.getRole().name()).isEqualTo(role);
        assertThat(updated.getPassword()).isEqualTo(password);
        assertThat(updated.getCreatedAt()).isEqualTo(createdAt);
        assertThat(users.findById(otherId).orElseThrow().getFullName()).isEqualTo("Khách khác");
        assertThat(loyalty.findByCustomerId(id)).isEmpty();
    }
    @ParameterizedTest @ValueSource(strings = {"CUSTOMER", "STAFF", "ADMIN"})
    void customerDirectoryPermissionsAndReadOnlyRoutes(String role) throws Exception {
        var actor = user(role.toLowerCase() + "@petcare.vn").roles(role);
        int expected = role.equals("CUSTOMER") ? 403 : 200;
        mvc.perform(get("/staff/customers").with(actor)).andExpect(status().is(expected));
        mvc.perform(get("/staff/customers/" + customerId).with(actor)).andExpect(status().is(expected));
        if (!role.equals("CUSTOMER")) {
            mvc.perform(post("/staff/customers/" + customerId).with(actor).with(csrf()).param("fullName", "Bị sửa"))
                .andExpect(status().isMethodNotAllowed());
            mvc.perform(get("/staff/customers/" + users.findByEmail("staff@petcare.vn").orElseThrow().getId()).with(actor))
                .andExpect(status().isNotFound());
            mvc.perform(get("/staff/customers/999999999").with(actor)).andExpect(status().isNotFound());
            assertThat(html(get("/staff/customers/" + customerId).with(actor))).doesNotContain("unchanged-hash", "Lưu thay đổi", "name=\"fullName\"");
        }
    }
    @Test void normalizedProfilePersistsUnicodeAndClearingReallyStoresNull() throws Exception {
        mvc.perform(complete(0)).andExpect(redirectedUrl("/account")).andExpect(flash().attribute("success", "Đã lưu thay đổi hồ sơ."));
        var saved = reload(customerId);
        assertThat(saved.getFullName()).isEqualTo("Nguyễn Văn Đạt");
        assertThat(saved.getPhone()).isEqualTo("+84 901 234 567");
        assertThat(saved.getStreet()).isEqualTo("12 Nguyễn Trãi");
        assertThat(saved.getWard()).isEqualTo("Phường Hạ Đình");
        assertThat(saved.getCity()).isEqualTo("Thành phố Hà Nội");
        assertThat(saved.getProfileRevision()).isEqualTo(1);
        mvc.perform(save("account-a@test.vn", "CUSTOMER", 1).param("fullName", "Nguyễn Văn Đạt").param("phone", " \t ")
                .param("street", "").param("ward", "  ").param("district", "").param("city", ""))
            .andExpect(redirectedUrl("/account"));
        var cleared = reload(customerId);
        assertThat(cleared.getPhone()).isNull(); assertThat(cleared.getStreet()).isNull(); assertThat(cleared.getWard()).isNull();
        assertThat(cleared.getDistrict()).isNull(); assertThat(cleared.getCity()).isNull();
        assertThat(html(get("/account").with(user("account-a@test.vn").roles("CUSTOMER")))).contains("Chưa cập nhật");
    }
    @Test void invalidFieldsShowVietnameseErrorsAndKeepRawInput() throws Exception {
        var raw = "  090+abc  ";
        var result = mvc.perform(save("account-a@test.vn", "CUSTOMER", 0).param("fullName", "  ").param("phone", raw)
                .param("street", "  12 Nguyễn Trãi  "))
            .andExpect(status().isOk()).andExpect(model().attributeHasFieldErrors("accountForm", "fullName", "phone", "ward", "district", "city"))
            .andExpect(content().string(containsString("Vui lòng nhập phường/xã."))).andReturn();
        var form = (AccountForm) result.getModelAndView().getModel().get("accountForm");
        assertThat(form.getPhone()).isEqualTo(raw);
        assertThat(form.getStreet()).isEqualTo("  12 Nguyễn Trãi  ");
        assertThat(org.springframework.web.util.HtmlUtils.htmlUnescape(result.getResponse().getContentAsString()))
            .contains("value=\"  090+abc  \"", "value=\"  12 Nguyễn Trãi  \"");
        assertThat(reload(customerId).getFullName()).isEqualTo("Nguyễn Văn Đạt");
        assertThat(reload(customerId).getProfileRevision()).isNull();
    }
    @ParameterizedTest @ValueSource(strings = {"1234567", "--------", "090abc4567", "090+1234567", "++84901234567", "0901234567+", "０９０１２３４５６７", "123456789012345678901"})
    void existingPhoneRuleRejectsInvalidValues(String phone) throws Exception {
        mvc.perform(save("account-a@test.vn", "CUSTOMER", 0).param("fullName", "Nguyễn Văn Đạt").param("phone", phone))
            .andExpect(status().isOk()).andExpect(model().attributeHasFieldErrors("accountForm", "phone"));
        assertThat(reload(customerId).getPhone()).isEqualTo("0901234567");
    }
    @ParameterizedTest @CsvSource({"'  +84  901 234 567  ', '+84 901 234 567'", "' (090) 123-4567 ', '(090) 123-4567'",
        "12345678,12345678", "12345678901234567890,12345678901234567890", "'090\t123\n4567','090 123 4567'"})
    void acceptedPhoneFormatsUseExactlyTheSharedNormalization(String raw, String normalized) throws Exception {
        mvc.perform(save("account-a@test.vn", "CUSTOMER", 0).param("fullName", "Nguyễn Văn Đạt").param("phone", raw))
            .andExpect(redirectedUrl("/account"));
        assertThat(reload(customerId).getPhone()).isEqualTo(normalized);
    }
    @Test void lengthLimitsApplyAfterTrimmingAndMissingRevisionIsRejected() throws Exception {
        mvc.perform(save("account-a@test.vn", "CUSTOMER", 0).param("fullName", "  " + "a".repeat(100) + "  "))
            .andExpect(redirectedUrl("/account"));
        assertThat(reload(customerId).getFullName()).hasSize(100);
        mvc.perform(post("/account").with(user("account-a@test.vn").roles("CUSTOMER")).with(csrf()).param("fullName", "Không có phiên bản"))
            .andExpect(status().isOk()).andExpect(model().attributeHasFieldErrors("accountForm", "profileRevision"));
        assertThat(reload(customerId).getFullName()).hasSize(100);
    }
    @ParameterizedTest @CsvSource({"fullName,101", "street,201", "ward,101", "district,101", "city,101"})
    void fieldLengthsAreEnforcedOnServer(String field, int length) throws Exception {
        // Thay đúng trường cần kiểm tra, không gửi nhiều giá trị cùng tên.
        var params = new org.springframework.util.LinkedMultiValueMap<String, String>();
        params.add("fullName", "Nguyễn Văn Đạt"); params.add("phone", "0901234567");
        params.add("street", "12 Nguyễn Trãi"); params.add("ward", "Phường Hạ Đình");
        params.add("district", "Quận Thanh Xuân"); params.add("city", "Thành phố Hà Nội");
        params.set(field, "a".repeat(length));
        mvc.perform(save("account-a@test.vn", "CUSTOMER", 0).params(params)).andExpect(status().isOk())
            .andExpect(model().attributeHasFieldErrors("accountForm", field));
    }
    @Test void csrfRequiredAndHtmlEscapedForOwnerAndStaff() throws Exception {
        mvc.perform(post("/account").with(user("account-a@test.vn").roles("CUSTOMER"))
            .param("fullName", "No CSRF").param("profileRevision", "0")).andExpect(status().isForbidden());
        mvc.perform(save("account-a@test.vn", "CUSTOMER", 0).param("fullName", "<script>alert(1)</script>"))
            .andExpect(redirectedUrl("/account"));
        for (var request : new MockHttpServletRequestBuilder[]{get("/account").with(user("account-a@test.vn").roles("CUSTOMER")),
            get("/staff/customers/" + customerId).with(user("staff@petcare.vn").roles("STAFF")),
            get("/staff/customers").with(user("admin@petcare.vn").roles("ADMIN"))}) {
            assertThat(html(request)).doesNotContain("<script>alert(1)</script>").contains("&lt;script&gt;alert(1)&lt;/script&gt;");
        }
    }
    @Test void loyaltyIsLiveAndUsesCurrentThresholdsInsteadOfStoredTier() throws Exception {
        var account = loyalty.saveAndFlush(new LoyaltyAccount(users.findById(customerId).orElseThrow()));
        var stale = new LoyaltyProperties(); stale.getTiers().get(MembershipTier.SILVER).setThreshold(400);
        account.credit(450, stale); loyalty.flush(); em.clear();
        assertThat(loyalty.findByCustomerId(customerId).orElseThrow().getTier()).isEqualTo(MembershipTier.SILVER);
        assertThat(html(get("/account").with(user("account-a@test.vn").roles("CUSTOMER")))).contains("Hạng Đồng", ">450<");
        account = loyalty.findByCustomerId(customerId).orElseThrow(); account.credit(1550, properties); loyalty.flush(); em.clear();
        mvc.perform(complete(0).param("points", "999999").param("tier", "BRONZE")).andExpect(redirectedUrl("/account"));
        assertThat(html(get("/account").with(user("account-a@test.vn").roles("CUSTOMER")))).contains("Hạng Vàng", ">2000<");
        assertThat(html(get("/staff/customers").with(user("staff@petcare.vn").roles("STAFF")))).contains("Hạng Vàng");
        assertThat(html(get("/staff/customers/" + customerId).with(user("admin@petcare.vn").roles("ADMIN")))).contains("Hạng Vàng", ">2000<");
    }
    @Test void staleFormGetsGlobalConflictAndDoesNotOverwriteNewData() throws Exception {
        mvc.perform(complete(0)).andExpect(redirectedUrl("/account"));
        mvc.perform(save("account-a@test.vn", "CUSTOMER", 0).param("fullName", "Form cũ"))
            .andExpect(status().isConflict()).andExpect(view().name("account/conflict"))
            .andExpect(content().string(containsString("Hồ sơ vừa được thay đổi ở một phiên khác")));
        assertThat(reload(customerId).getFullName()).isEqualTo("Nguyễn Văn Đạt");
        assertThat(reload(customerId).getPhone()).isEqualTo("+84 901 234 567");
    }
    @Test void directoryAndCheckoutReflectUpdatesWhileExistingOrderKeepsDeliverySnapshot() throws Exception {
        em.createNativeQuery("update users set full_name = :name where id = :id").setParameter("name", "Tên hồ sơ trước đây")
            .setParameter("id", customerId).executeUpdate(); em.clear();
        var form = ProductFactoryTest.form(ProductType.ACCESSORY, "Phụ kiện hồ sơ", "80000"); form.setStockQuantity(5);
        var cart = new Cart(users.findById(customerId).orElseThrow());
        cart.add(products.saveAndFlush(new ProductFactory().create(form)), 1);
        var orderId = orders.saveAndFlush(Order.fromCart(cart, "Địa chỉ giao hàng trước đây", "0987654321")).getId();
        mvc.perform(complete(0)).andExpect(redirectedUrl("/account")); em.clear();
        for (var role : new String[]{"STAFF", "ADMIN"}) {
            var actor = user(role.toLowerCase() + "@petcare.vn").roles(role);
            assertThat(html(get("/staff/customers").param("q", "account-a").with(actor)))
                .contains("Nguyễn Văn Đạt", "+84 901 234 567").doesNotContain("Tên hồ sơ trước đây");
            assertThat(html(get("/staff/customers/" + customerId).with(actor))).contains("Phường Hạ Đình", "Thành phố Hà Nội");
            assertThat(html(get("/staff/orders/" + orderId).with(actor))).contains("Thông tin giao hàng của đơn này", "Địa chỉ giao hàng trước đây", "0987654321", "href=\"/staff/customers/" + customerId + "\"")
                .doesNotContain("+84 901 234 567", "Phường Hạ Đình");
            assertThat(html(get("/staff/orders").with(actor))).contains("href=\"/staff/customers/" + customerId + "\"");
        }
        var result = mvc.perform(get("/checkout").with(user("account-a@test.vn").roles("CUSTOMER"))).andExpect(status().isOk()).andReturn();
        var suggestion = (CheckoutForm) result.getModelAndView().getModel().get("checkoutForm");
        assertThat(suggestion.getRecipientPhone()).isEqualTo("+84 901 234 567");
        assertThat(suggestion.getShippingAddress()).isEqualTo("12 Nguyễn Trãi, Phường Hạ Đình, Quận Thanh Xuân, Thành phố Hà Nội");
        var oldOrder = orders.findById(orderId).orElseThrow();
        assertThat(oldOrder.getShippingAddress()).isEqualTo("Địa chỉ giao hàng trước đây");
        assertThat(oldOrder.getRecipientPhone()).isEqualTo("0987654321");
        em.createNativeQuery("update users set city = null where id = :id").setParameter("id", customerId).executeUpdate(); em.clear();
        result = mvc.perform(get("/checkout").with(user("account-a@test.vn").roles("CUSTOMER"))).andExpect(status().isOk()).andReturn();
        assertThat(((CheckoutForm) result.getModelAndView().getModel().get("checkoutForm")).getShippingAddress()).isNull();
    }
    @Test
    void checkoutOverridesAreSnapshotsAndNeverWriteBackToProfile() throws Exception {
        mvc.perform(complete(0)).andExpect(redirectedUrl("/account"));
        var product = ProductFactoryTest.form(ProductType.ACCESSORY, "Phụ kiện giao riêng", "80000"); product.setStockQuantity(5);
        var productId = products.saveAndFlush(new ProductFactory().create(product)).getId();
        mvc.perform(post("/cart/items").with(user("account-a@test.vn").roles("CUSTOMER")).with(csrf())
                .param("productId", productId.toString()).param("quantity", "1")).andExpect(redirectedUrl("/cart"));
        var result = mvc.perform(post("/checkout").with(user("account-a@test.vn").roles("CUSTOMER")).with(csrf()).param("recipientPhone", "0987654321")
                .param("shippingAddress", "Địa chỉ riêng cho đơn này"))
            .andExpect(status().is3xxRedirection()).andReturn();
        long id = Long.parseLong(result.getResponse().getRedirectedUrl().substring("/orders/".length()));
        var saved = reload(customerId);
        assertThat(saved.getPhone()).isEqualTo("+84 901 234 567");
        assertThat(saved.getStreet()).isEqualTo("12 Nguyễn Trãi");
        assertThat(saved.getProfileRevision()).isEqualTo(1);
        var order = orders.findById(id).orElseThrow();
        assertThat(order.getShippingAddress()).isEqualTo("Địa chỉ riêng cho đơn này");
        assertThat(order.getRecipientPhone()).isEqualTo("0987654321");
    }
    @ParameterizedTest @CsvSource({"-1,-5", "abc,NaN", "2147483648,2147483648", "9999999999999999999999,0", "1000000,999999"})
    void invalidPaginationNeverCausesServerError(String page, String size) throws Exception {
        mvc.perform(get("/staff/customers").with(user("staff@petcare.vn").roles("STAFF"))
            .param("page", page).param("size", size).param("q", "x".repeat(1000))).andExpect(status().isOk());
    }
    @ParameterizedTest @ValueSource(strings = {"Nguyễn Văn", "ACCOUNT-A@TEST.VN", "090123"})
    void searchesNameEmailAndPhoneInCustomerDirectory(String query) throws Exception {
        assertThat(html(get("/staff/customers").with(user("staff@petcare.vn").roles("STAFF")).param("q", query)))
            .contains("account-a@test.vn").doesNotContain("account-b@test.vn");
    }
    @ParameterizedTest @ValueSource(strings = {"%", "_", "[", "!", "' or 1=1 --"})
    void searchTreatsWildcardsAndSqlAsLiteralText(String query) throws Exception {
        assertThat(html(get("/staff/customers").with(user("staff@petcare.vn").roles("STAFF")).param("q", query)))
            .contains("Không có khách hàng phù hợp").doesNotContain("account-a@test.vn", "account-b@test.vn");
    }
    @Test void paginationReturnsDistinctCustomersAndKeepsFilter() throws Exception {
        var first = html(get("/staff/customers").with(user("staff@petcare.vn").roles("STAFF")).param("q", "@test.vn").param("size", "1"));
        assertThat(first).contains("account-a@test.vn", "Trang sau").doesNotContain("account-b@test.vn");
        var second = html(get("/staff/customers").with(user("staff@petcare.vn").roles("STAFF")).param("q", "@test.vn").param("size", "1").param("page", "1"));
        assertThat(second).contains("account-b@test.vn", "Trang trước").doesNotContain("account-a@test.vn");
    }
    @ParameterizedTest @ValueSource(strings = {"GUEST", "CUSTOMER", "STAFF", "ADMIN"})
    void navigationVisibilityAndCurrentPageFollowRole(String role) throws Exception {
        var request = get("/");
        if (!role.equals("GUEST")) request.with(user(role.toLowerCase() + "@petcare.vn").roles(role));
        String home = html(request);
        assertThat(home.contains("href=\"/account\"")).isEqualTo(!role.equals("GUEST"));
        assertThat(home.contains("href=\"/staff/customers\"")).isEqualTo(role.equals("STAFF") || role.equals("ADMIN"));
        // Giới hạn ở header để liên kết trong trang chủ không che mất lỗi menu.
        String menu = header(home);
        if (role.equals("GUEST")) {
            assertThat(menu).doesNotContain("href=\"/account\"", "pc-account-link", "Tài khoản của tôi", "action=\"/logout\"");
        }
        if (!role.equals("GUEST")) {
            String name = role.toLowerCase() + "@petcare.vn";
            accountLink(menu, "", name, false);
            // CUSTOMER: ô tên ngoài details, sau Menu; STAFF/ADMIN giữ cấu trúc thu gọn cũ.
            String beforeAccount = role.equals("CUSTOMER")
                ? "<a[^>]*href=\"/subscriptions\"[^>]*>Gói của tôi</a></li>\\s*</ul>\\s*</details>\\s*"
                : "<details\\b[^>]*class=\"pc-menu\"[^>]*>.*<div class=\"pc-menu-links\">.*"
                    + "<a[^>]*href=\"" + Pattern.quote(Map.of("STAFF", "/staff", "ADMIN", "/admin/subscriptions").get(role))
                    + "\"[^>]*>[^<]+</a>\\s*";
            String afterLogout = role.equals("CUSTOMER") ? "\\s*</nav>" : "\\s*</div></details>";
            assertThat(menu).containsPattern("(?s)" + beforeAccount
                + "<a[^>]*class=\"pc-account-link\"[^>]*href=\"/account\"[^>]*>" + Pattern.quote(name) + "</a>\\s*"
                + "<form[^>]*action=\"/logout\"[^>]*method=\"post\"[^>]*>\\s*"
                + "<input[^>]*name=\"_csrf\"[^>]*value=\"[^\"]+\"[^>]*\\s*/?>\\s*"
                + "<button[^>]*>Đăng xuất</button></form>" + afterLogout);
            String profile = html(get("/account").with(user(role.toLowerCase() + "@petcare.vn").roles(role)));
            assertThat(profile).containsPattern("<a[^>]*href=\"/account\"[^>]*aria-current=\"page\"");
            accountLink(header(profile), "", name, true);
        }
        if (role.equals("STAFF") || role.equals("ADMIN")) {
            var actor = user(role.toLowerCase() + "@petcare.vn").roles(role);
            assertThat(html(get("/staff/customers/" + customerId).with(actor)))
                .containsPattern("<a[^>]*href=\"/staff/customers\"[^>]*aria-current=\"page\"");
            String dashboard = html(get("/staff").with(actor));
            assertThat(dashboard.substring(dashboard.indexOf("<main"))).contains("href=\"/staff/customers\"");
        }
    }

    @ParameterizedTest
    @CsvSource({"CUSTOMER,/account/,true", "STAFF,/account/,true", "ADMIN,/account/,true",
        "CUSTOMER,/account/preferences,true", "STAFF,/account/preferences,true", "ADMIN,/account/preferences,true",
        "CUSTOMER,/account-extra,false", "STAFF,/account-extra,false", "ADMIN,/account-extra,false"})
    void accountSelectionIncludesChildrenButNotSimilarPrefixes(String role, String path, boolean current) throws Exception {
        // Chưa có route con: dùng header trang 404 thật, không thêm controller chỉ để kiểm tra tiền tố.
        String name = role.toLowerCase() + "@petcare.vn";
        String page = mvc.perform(get(path).with(user(name).roles(role))).andExpect(status().isNotFound())
            .andReturn().getResponse().getContentAsString();
        accountLink(header(page), "", name, current);
    }

    @ParameterizedTest @ValueSource(strings = {"CUSTOMER", "STAFF", "ADMIN"})
    void accountLinkPreservesApplicationContextPath(String role) throws Exception {
        String name = role.toLowerCase() + "@petcare.vn";
        String page = html(get("/petcare/account").contextPath("/petcare").with(user(name).roles(role)));
        accountLink(header(page), "/petcare", name, true);
    }

    @ParameterizedTest @ValueSource(strings = {"CUSTOMER", "STAFF", "ADMIN"})
    void longAccountNameKeepsFullTextAndEscapedAccessibleAttributes(String role) throws Exception {
        String name = "Nguyễn \"An\" <Bạn> & " + "tên-rất-dài-".repeat(20) + "@example.vn";
        String menu = header(html(get("/").with(user(name).roles(role))));
        accountLink(menu, "", name, false);
        assertThat(menu).doesNotContain("<Bạn>", "<script", "onclick=");
    }
}
