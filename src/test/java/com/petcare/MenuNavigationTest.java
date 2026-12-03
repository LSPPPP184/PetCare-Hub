package com.petcare;

import com.petcare.repository.ProductRepository;
import com.petcare.domain.ProductType;
import com.petcare.domain.factory.ProductFactory;
import com.petcare.dto.ProductForm;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Kiểm tra menu render thật: đánh dấu đúng khu vực và giữ nguyên quyền truy cập. */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:menu_navigation;MODE=MSSQLServer;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
@ActiveProfiles("test")
class MenuNavigationTest {
    @Autowired MockMvc mvc;
    @Autowired ProductRepository products;

    private static final List<String> CUSTOMER_MENU = List.of(
        "/quiz/results|Kết quả quiz gần nhất", "/quiz/history|Lịch sử quiz của tôi",
        "/my-pets|Thú cưng của tôi", "/my-pets/new|Thêm thú cưng", "/appointments|Lịch hẹn của tôi",
        "/checkout|Đặt hàng", "/orders|Đơn hàng của tôi", "/membership|Thẻ thành viên", "/subscriptions|Gói của tôi");

    private String section(String html, String tag) {
        var matcher = Pattern.compile("<" + tag + "\\b[^>]*>.*?</" + tag + ">", Pattern.DOTALL).matcher(html);
        assertThat(matcher.find()).as("Có phần tử %s", tag).isTrue();
        String result = matcher.group();
        assertThat(matcher.find()).as("Chỉ một phần tử %s", tag).isFalse();
        return result;
    }

    private List<String> destinations(String html) {
        var links = new ArrayList<String>();
        var anchors = Pattern.compile("<a\\b[^>]*href=\"([^\"]+)\"[^>]*>(.*?)</a>", Pattern.DOTALL).matcher(html);
        while (anchors.find()) links.add(anchors.group(1) + "|" + anchors.group(2).replaceAll("<[^>]*>", "").strip());
        return links;
    }

    private void customerMenuCurrent(String html, boolean expected) {
        String summary = section(section(html, "header"), "summary");
        assertThat(summary).contains("aria-label=\"Menu tài khoản\"").doesNotContain("aria-current", "tabindex=\"-1\"");
        assertThat(summary.contains("pc-customer-menu-current")).isEqualTo(expected);
    }

    // HTML5 có thẻ void, không dùng bộ phân tích XML/XPath cho phản hồi Thymeleaf.
    private List<Map<String, String>> menuLinks(String html) {
        var header = Pattern.compile("<header\\b[^>]*>(.*?)</header>", Pattern.DOTALL).matcher(html);
        assertThat(header.find()).isTrue();
        var links = new ArrayList<Map<String, String>>();
        var anchors = Pattern.compile("<a\\b([^>]*)>").matcher(header.group(1));
        while (anchors.find()) {
            var attributes = new HashMap<String, String>();
            var pairs = Pattern.compile("([\\w:-]+)=\"([^\"]*)\"").matcher(anchors.group(1));
            while (pairs.find()) attributes.put(pairs.group(1), pairs.group(2));
            links.add(attributes);
        }
        assertThat(links).isNotEmpty();
        return links;
    }

    private String current(MockHttpServletRequestBuilder request, String... hrefs) throws Exception {
        var html = mvc.perform(request).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        var links = menuLinks(html);
        assertThat(links.stream().filter(a -> a.containsKey("aria-current")).map(a -> a.get("href")))
            .containsExactlyInAnyOrder(hrefs);
        assertThat(links.stream().filter(a -> Arrays.asList(a.getOrDefault("class", "").split("\\s+")).contains("pc-nav-current"))
            .map(a -> a.get("href"))).containsExactlyInAnyOrder(hrefs);
        links.stream().filter(a -> a.containsKey("aria-current"))
            .forEach(a -> assertThat(a.get("aria-current")).isEqualTo("page"));
        return html;
    }

    @ParameterizedTest
    @CsvSource({"/, /", "/products, /products", "/login, /login", "/register, /register",
        "/quiz, /quiz", "/quiz/results, /quiz/results", "/appointments/services, /appointments/services"})
    void guestCurrentPageAndOtherLinksRemainInactive(String path, String href) throws Exception {
        current(get(path), href);
    }

    @ParameterizedTest
    @CsvSource({"/account, /account", "/cart, /cart", "/checkout, /checkout", "/orders, /orders",
        "/appointments, /appointments", "/my-pets, /my-pets", "/my-pets/new, /my-pets/new",
        "/membership, /membership", "/subscriptions, /subscriptions", "/quiz/history, /quiz/history",
        "/appointments/services, /appointments/services", "/products, /products", "/quiz, /quiz",
        "/quiz/results, /quiz/results", "/, /"})
    void customerCurrentPageAndOtherLinksRemainInactive(String path, String href) throws Exception {
        String html = current(get(path).with(user("customer@petcare.vn").roles("CUSTOMER")), href);
        customerMenuCurrent(html, CUSTOMER_MENU.stream().anyMatch(entry -> entry.startsWith(href + "|")));
    }

    @ParameterizedTest @ValueSource(strings = {"", "/petcare"})
    void customerHeaderSeparatesExactlyNineMenuItemsFromPrimaryAndAccount(String contextPath) throws Exception {
        String html = mvc.perform(get(contextPath + "/").contextPath(contextPath)
                .with(user("customer@petcare.vn").roles("CUSTOMER")))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String header = section(html, "header");
        String nav = section(header, "nav");
        String details = section(nav, "details");
        assertThat(Pattern.compile("<details\\b").matcher(header).results().count()).isEqualTo(1);
        assertThat(section(header, "summary")).contains(">Menu</summary>");
        assertThat(details).contains("class=\"pc-menu pc-customer-menu\"")
            .doesNotContain("href=\"" + contextPath + "/account\"", "<form", "<script");
        assertThat(destinations(details)).containsExactlyElementsOf(CUSTOMER_MENU.stream().map(entry -> contextPath + entry).toList());
        assertThat(Pattern.compile("<li>").matcher(section(details, "ul")).results().count()).isEqualTo(9);
        String outside = nav.replace(details, "");
        assertThat(destinations(outside)).containsExactly(
            contextPath + "/|PetCare Hub", contextPath + "/products|Danh mục", contextPath + "/quiz|Quiz chọn thú cưng",
            contextPath + "/appointments/services|Đặt lịch dịch vụ", contextPath + "/cart|Giỏ hàng",
            contextPath + "/account|customer@petcare.vn");
        assertThat(Pattern.compile("<li>").matcher(section(outside, "ul")).results().count()).isEqualTo(4);
        assertThat(nav.indexOf("href=\"" + contextPath + "/cart\"")).isLessThan(nav.indexOf("<details"));
        assertThat(nav.indexOf("</details>")).isLessThan(nav.indexOf("href=\"" + contextPath + "/account\""));
        assertThat(section(outside, "form")).contains("action=\"" + contextPath + "/logout\"", "method=\"post\"", ">Đăng xuất</button>")
            .containsPattern("name=\"_csrf\"[^>]*value=\"[^\"]+\"");
        assertThat(header).doesNotContain("<script", "style=", "onclick=");
        customerMenuCurrent(html, false);
    }

    @ParameterizedTest @CsvSource({"/orders/999999, /orders", "/quiz/history/999999, /quiz/history",
        "/my-pets/missing/profile, /my-pets", "/subscriptions/missing, /subscriptions"})
    void customerMenuChildrenStayCurrentWithContextPath(String path, String href) throws Exception {
        // Dùng header lỗi thật để kiểm tra đường dẫn con, không thêm route hoặc dữ liệu nghiệp vụ.
        String html = mvc.perform(get("/petcare" + path).contextPath("/petcare")
                .with(user("customer@petcare.vn").roles("CUSTOMER")))
            .andExpect(status().isNotFound()).andReturn().getResponse().getContentAsString();
        assertThat(menuLinks(html).stream().filter(a -> a.containsKey("aria-current")).map(a -> a.get("href")))
            .containsExactly("/petcare" + href);
        customerMenuCurrent(html, true);
    }

    @ParameterizedTest @ValueSource(strings = {"/orders-extra", "/quiz/history-extra", "/my-pets-extra", "/subscriptions-extra"})
    void customerMenuDoesNotMatchSimilarPrefixes(String path) throws Exception {
        String html = mvc.perform(get(path).with(user("customer@petcare.vn").roles("CUSTOMER")))
            .andExpect(status().isNotFound()).andReturn().getResponse().getContentAsString();
        assertThat(menuLinks(html)).noneMatch(a -> a.containsKey("aria-current"));
        customerMenuCurrent(html, false);
    }

    @ParameterizedTest @ValueSource(strings = {"GUEST", "STAFF", "ADMIN"})
    void otherRolesKeepOriginalHeaderDestinationsAndOrder(String role) throws Exception {
        var request = get("/");
        if (!role.equals("GUEST")) request.with(user(role.toLowerCase() + "@petcare.vn").roles(role));
        String header = section(mvc.perform(request).andExpect(status().isOk()).andReturn().getResponse().getContentAsString(), "header");
        String nav = section(header, "nav");
        String details = section(nav, "details");
        var expected = new ArrayList<String>();
        if (!role.equals("GUEST")) expected.add("/staff/customers|Khách hàng");
        expected.addAll(List.of("/products|Danh mục", "/quiz|Quiz chọn thú cưng", "/quiz/results|Kết quả quiz gần nhất"));
        if (!role.equals("GUEST")) expected.add("/quiz/history|Lịch sử quiz của tôi");
        expected.add("/appointments/services|Đặt lịch dịch vụ");
        if (role.equals("GUEST")) expected.addAll(List.of("/register|Đăng ký", "/login|Đăng nhập"));
        else {
            expected.addAll(List.of("/staff/health|Theo dõi tiêm phòng", "/staff/health?status=DUE_SOON|Sắp đến hạn tiêm",
                "/staff/health?status=OVERDUE|Quá hạn tiêm", "/staff/health/pets|Hồ sơ sức khỏe cửa hàng",
                "/staff/appointments|Lịch làm việc", "/staff/products|Quản lý sản phẩm", "/staff/orders|Quản lý đơn hàng"));
            if (role.equals("ADMIN")) expected.add("/admin|Quản trị");
            expected.add("/staff|Nhân viên");
            if (role.equals("ADMIN")) expected.addAll(List.of("/admin/members|Quản lý thành viên", "/admin/subscriptions|Gói đang hoạt động"));
            expected.add("/account|" + role.toLowerCase() + "@petcare.vn");
        }
        assertThat(destinations(details)).containsExactlyElementsOf(expected);
        assertThat(destinations(nav.replace(details, ""))).containsExactly("/|PetCare Hub");
        assertThat(nav).contains("class=\"container py-3 d-flex flex-wrap gap-3 align-items-center\"");
        assertThat(details).startsWith("<details class=\"pc-menu\"><summary>Menu</summary><div class=\"pc-menu-links\">");
        assertThat(header).doesNotContain("pc-customer-", "Menu tài khoản");
    }

    @ParameterizedTest
    @CsvSource({"STAFF, /staff", "ADMIN, /admin"})
    void roleDashboardIsCurrent(String role, String path) throws Exception {
        current(get(path).with(user(role.toLowerCase() + "@petcare.vn").roles(role)), path);
    }

    @ParameterizedTest
    @CsvSource({"/staff/products, /staff/products", "/staff/products/new, /staff/products",
        "/staff/orders, /staff/orders", "/staff/appointments, /staff/appointments",
        "/staff/health, /staff/health", "/staff/health/pets, /staff/health/pets"})
    void staffChildPageMarksItsSectionAndDashboardParent(String path, String href) throws Exception {
        current(get(path).with(user("staff@petcare.vn").roles("STAFF")), "/staff", href);
    }

    @ParameterizedTest
    @CsvSource({"/admin/members, /admin/members", "/admin/subscriptions, /admin/subscriptions"})
    void adminChildPageMarksItsSectionAndDashboardParent(String path, String href) throws Exception {
        current(get(path).with(user("admin@petcare.vn").roles("ADMIN")), "/admin", href);
    }

    @ParameterizedTest
    @CsvSource({"DUE_SOON", "OVERDUE"})
    void healthFiltersDoNotMarkEachOther(String status) throws Exception {
        current(get("/staff/health").param("status", status).with(user("staff@petcare.vn").roles("STAFF")),
            "/staff", "/staff/health?status=" + status);
    }

    @Test @Transactional void productDetailMarksCatalogParent() throws Exception {
        var form = new ProductForm();
        form.setType(ProductType.ACCESSORY);
        form.setName("Phụ kiện kiểm tra điều hướng");
        form.setStockQuantity(1);
        var id = products.save(new ProductFactory().create(form)).getId();
        current(get("/products/" + id), "/products");
    }

    @Test void applicationContextPathDoesNotBreakSelection() throws Exception {
        current(get("/petcare/products").contextPath("/petcare"), "/petcare/products");
    }

    @ParameterizedTest
    @CsvSource({"STAFF, ACTIVE", "STAFF, HIDDEN", "STAFF, ALL",
        "ADMIN, ACTIVE", "ADMIN, HIDDEN", "ADMIN, ALL"})
    void productFiltersKeepManagementCurrent(String role, String status) throws Exception {
        current(get("/staff/products").param("status", status).with(user("viewer").roles(role)),
            "/staff/products", "/staff");
    }

    @ParameterizedTest
    @ValueSource(strings = {"STAFF", "ADMIN"})
    @Transactional
    void hiddenProductChildrenKeepManagementCurrent(String role) throws Exception {
        var product = new ProductFactory().create(
            ProductFactoryTest.form(ProductType.ACCESSORY, "Phụ kiện ẩn kiểm tra menu", "80000"));
        product.hide();
        var id = products.saveAndFlush(product).getId();
        for (String path : new String[]{"/staff/products/" + id, "/staff/products/" + id + "/edit"}) {
            current(get(path).with(user("viewer").roles(role)), "/staff/products", "/staff");
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "/petcare"})
    @Transactional
    void hiddenProductDeleteConfirmationKeepsManagementCurrent(String contextPath) throws Exception {
        var product = new ProductFactory().create(
            ProductFactoryTest.form(ProductType.ACCESSORY, "Phụ kiện ẩn xác nhận xóa", "80000"));
        product.hide();
        var id = products.saveAndFlush(product).getId();
        current(get(contextPath + "/admin/products/" + id + "/delete").contextPath(contextPath)
                .with(user("viewer").roles("ADMIN")),
            contextPath + "/staff/products", contextPath + "/admin");
    }

    @ParameterizedTest
    @ValueSource(strings = {"STAFF", "ADMIN"})
    void hiddenFilterPreservesSelectionWithApplicationContextPath(String role) throws Exception {
        current(get("/petcare/staff/products?status=HIDDEN").contextPath("/petcare")
                .with(user("viewer").roles(role)),
            "/petcare/staff/products", "/petcare/staff");
    }

    @Test void errorPageDoesNotMarkAnUnrelatedMenuLink() throws Exception {
        var html = mvc.perform(get("/products-extra")).andExpect(status().isNotFound())
            .andReturn().getResponse().getContentAsString();
        assertThat(menuLinks(html)).noneMatch(a -> a.containsKey("aria-current"));
    }

    @Test void staffCannotSeeOrOpenAdminNavigation() throws Exception {
        var html = mvc.perform(get("/staff").with(user("staff@petcare.vn").roles("STAFF")))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(menuLinks(html)).noneMatch(a -> a.getOrDefault("href", "").startsWith("/admin"));
        mvc.perform(get("/admin").with(user("staff@petcare.vn").roles("STAFF")))
            .andExpect(status().isForbidden());
    }
}
