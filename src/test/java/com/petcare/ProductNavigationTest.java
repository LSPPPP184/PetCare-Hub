package com.petcare;

import com.petcare.domain.ProductType;
import com.petcare.domain.factory.ProductFactory;
import com.petcare.repository.ProductRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ProductNavigationTest {
    @Autowired
    private MockMvc mvc;

    @Autowired
    private ProductRepository products;

    private String header(String html) {
        var matcher = Pattern.compile("<header\\b[^>]*>(.*?)</header>", Pattern.DOTALL).matcher(html);
        assertThat(matcher.find()).isTrue();
        return matcher.group(1);
    }

    @ParameterizedTest
    @ValueSource(strings = {"/", "/products"})
    void guestSeesCatalogWithoutManagementLink(String path) throws Exception {
        var html = mvc.perform(get(path)).andExpect(status().isOk())
            .andReturn().getResponse().getContentAsString();

        assertThat(header(html)).containsPattern("<a\\b(?=[^>]*href=\"/products\")[^>]*>Danh mục</a>")
            .doesNotContain("href=\"/staff/products\"", "Quản lý sản phẩm",
                "Sản phẩm đã ẩn", "href=\"/staff/products?status=HIDDEN\"");
    }

    @ParameterizedTest
    @CsvSource({"CUSTOMER, false", "STAFF, true", "ADMIN, true"})
    void headerShowsManagementOnlyToStaffAndAdmin(String role, boolean managementVisible) throws Exception {
        for (String path : new String[]{"/", "/products"}) {
            var html = mvc.perform(get(path).with(user("viewer").roles(role)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
            String menu = header(html);

            assertThat(menu).doesNotContain("Sản phẩm đã ẩn", "href=\"/staff/products?status=HIDDEN\"");
            assertThat(menu).containsPattern("<a\\b(?=[^>]*href=\"/products\")[^>]*>Danh mục</a>");
            assertThat(Pattern.compile("<a\\b(?=[^>]*href=\"/staff/products\")[^>]*>Quản lý sản phẩm</a>")
                .matcher(menu).find()).isEqualTo(managementVisible);
            if (!managementVisible) {
                assertThat(menu).doesNotContain("href=\"/staff/products\"");
            }
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"STAFF", "ADMIN"})
    @Transactional
    void hiddenFilterAndLegacyUrlKeepActionsAndCount(String role) throws Exception {
        var product = new ProductFactory().create(
            ProductFactoryTest.form(ProductType.ACCESSORY, "Phụ kiện ẩn kiểm tra điều hướng", "80000"));
        product.hide();
        products.saveAndFlush(product);
        long hiddenCount = products.countByActive(false);

        var management = mvc.perform(get("/staff/products").with(user("viewer").roles(role)))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        var tabs = Pattern.compile("<nav\\b[^>]*aria-label=\"Trạng thái sản phẩm\"[^>]*>(.*?)</nav>", Pattern.DOTALL)
            .matcher(management);
        assertThat(tabs.find()).isTrue();
        var hiddenLink = Pattern.compile("<a\\b[^>]*href=\"([^\"]+)\"[^>]*>Đã ẩn</a>").matcher(tabs.group(1));
        assertThat(hiddenLink.find()).isTrue();
        String filterUrl = hiddenLink.group(1).replace("&amp;", "&");
        assertThat(filterUrl).startsWith("/staff/products?").contains("status=HIDDEN");

        for (String url : new String[]{filterUrl, "/staff/products?status=HIDDEN"}) {
            var html = mvc.perform(get(url).with(user("viewer").roles(role)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
            assertThat(header(html)).doesNotContain("Sản phẩm đã ẩn");
            assertThat(html).contains("Phụ kiện ẩn kiểm tra điều hướng", "Hiển thị lại",
                    "action=\"/staff/products/" + product.getId() + "/show\"",
                    "Sản phẩm đã ẩn: " + hiddenCount + "</span>")
                .containsPattern("<span[^>]*class=\"badge badge-product\"[^>]*data-active=\"false\"[^>]*>Đã ẩn</span>")
                .containsPattern("<a\\b(?=[^>]*aria-current=\"page\")(?=[^>]*href=\"[^\"]*status=HIDDEN)[^>]*>Đã ẩn</a>")
                .doesNotContain("/" + product.getId() + "/hide");
            if (role.equals("ADMIN")) {
                assertThat(html).contains("href=\"/admin/products/" + product.getId() + "/delete\"", "Xóa vĩnh viễn");
            } else {
                assertThat(html).doesNotContain("Xóa vĩnh viễn", "/admin/products/");
            }
        }
    }

    @Test
    void hiddenListStillRejectsCustomerAndRedirectsGuestToLogin() throws Exception {
        mvc.perform(get("/staff/products?status=HIDDEN").with(user("viewer").roles("CUSTOMER")))
            .andExpect(status().isForbidden());
        mvc.perform(get("/staff/products?status=HIDDEN"))
            .andExpect(status().isFound()).andExpect(redirectedUrlPattern("**/login"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"STAFF", "ADMIN"})
    void homeHiddenProductsLinkRemainsOutsideHeader(String role) throws Exception {
        var html = mvc.perform(get("/").with(user("viewer").roles(role)))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(header(html)).doesNotContain("Sản phẩm đã ẩn");
        var main = Pattern.compile("<main\\b[^>]*>(.*?)</main>", Pattern.DOTALL).matcher(html);
        assertThat(main.find()).isTrue();
        assertThat(main.group(1)).containsPattern("<a\\b[^>]*href=\"/staff/products\\?status=HIDDEN\"[^>]*>Sản phẩm đã ẩn</a>");
        mvc.perform(get("/staff/products?status=HIDDEN").with(user("viewer").roles(role)))
            .andExpect(status().isOk());
    }

    @Test
    void homeLinksToCatalogAndExistingGroupFilters() throws Exception {
        var html = mvc.perform(get("/")).andExpect(status().isOk())
            .andReturn().getResponse().getContentAsString();

        assertThat(html).contains("href=\"/products\">Xem danh mục</a>",
            "href=\"/products?group=PET\">Thú cưng</a>",
            "href=\"/products?group=ACCESSORY\">Phụ kiện</a>",
            "href=\"/products?group=SERVICE\">Dịch vụ</a>");
    }
}
