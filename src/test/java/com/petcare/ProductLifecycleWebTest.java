package com.petcare;

import com.petcare.domain.*;
import com.petcare.domain.factory.ProductFactory;
import com.petcare.repository.ProductRepository;
import com.petcare.service.ProductService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;
import static org.assertj.core.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest @AutoConfigureMockMvc @ActiveProfiles("test") @Transactional
class ProductLifecycleWebTest {
    @Autowired MockMvc mvc;
    @Autowired ProductRepository products;
    @Autowired ProductService service;
    @Autowired EntityManager em;

    private Product product() {
        return products.saveAndFlush(new ProductFactory().create(ProductFactoryTest.form(ProductType.PET, "Mèo <b>Mướp</b>", "80000")));
    }
    private MockHttpServletRequestBuilder actor(MockHttpServletRequestBuilder request, String role) {
        return role.equals("GUEST") ? request : request.with(user("viewer").roles(role));
    }

    @ParameterizedTest @ValueSource(strings = {"GUEST", "CUSTOMER", "STAFF", "ADMIN"})
    void roleMatrixForEveryLifecycleEndpoint(String role) throws Exception {
        var p = product(); var id = p.getId();
        boolean staff = role.equals("STAFF") || role.equals("ADMIN");
        int denied = role.equals("GUEST") ? 302 : 403;
        mvc.perform(actor(get("/staff/products"), role)).andExpect(status().is(staff ? 200 : denied));
        mvc.perform(actor(post("/staff/products/{id}/hide", id).with(csrf()).param("version", "0"), role))
            .andExpect(status().is(staff ? 302 : denied));
        mvc.perform(actor(post("/staff/products/{id}/show", id).with(csrf()).param("version", Long.toString(p.getVersion())), role))
            .andExpect(status().is(staff ? 302 : denied));
        mvc.perform(actor(get("/admin/products/{id}/delete", id), role))
            .andExpect(status().is(role.equals("ADMIN") ? 200 : denied));
        mvc.perform(actor(post("/admin/products/{id}/delete", id).with(csrf()).param("version", Long.toString(p.getVersion())), role))
            .andExpect(status().is(role.equals("ADMIN") ? 302 : denied));
        assertThat(products.existsById(id)).isEqualTo(!role.equals("ADMIN"));
        if (role.equals("GUEST")) mvc.perform(get("/admin/products/{id}/delete", id)).andExpect(redirectedUrlPattern("**/login"));
    }

    @Test void missingCsrfMissingVersionAndUnknownIdsCannotMutate() throws Exception {
        var p = product();
        for (String route : new String[]{"/staff/products/{id}/hide", "/staff/products/{id}/show", "/admin/products/{id}/delete"}) {
            mvc.perform(post(route, p.getId()).with(user("admin").roles("ADMIN")).param("version", "0"))
                .andExpect(status().isForbidden());
            mvc.perform(post(route, p.getId()).with(user("admin").roles("ADMIN")).with(csrf()))
                .andExpect(status().isBadRequest());
            mvc.perform(post(route, Long.MAX_VALUE).with(user("admin").roles("ADMIN")).with(csrf()).param("version", "0"))
                .andExpect(status().isNotFound());
        }
        for (String route : new String[]{"/staff/products/{id}", "/admin/products/{id}/delete"})
            mvc.perform(get(route, Long.MAX_VALUE).with(user("admin").roles("ADMIN"))).andExpect(status().isNotFound());
        assertThat(products.existsById(p.getId())).isTrue();
    }

    @Test void confirmationIsEscapedAndGetNeverDeletes() throws Exception {
        var p = product();
        String html = mvc.perform(get("/admin/products/{id}/delete", p.getId()).with(user("admin").roles("ADMIN")))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(html).contains("không thể khôi phục", "Mèo &lt;b&gt;Mướp&lt;/b&gt;", "name=\"_csrf\"", "Hủy, quay lại quản lý")
            .doesNotContain("Mèo <b>Mướp</b>", "confirm(", "style=");
        assertThat(products.existsById(p.getId())).isTrue();
        mvc.perform(get("/staff/products/{id}/hide", p.getId()).with(user("staff").roles("STAFF"))).andExpect(status().isMethodNotAllowed());
    }
    @Test void relatedDataRefusalUsesVietnameseFlash() throws Exception {
        var p = product();
        var customer = new User("Khách", "delete-web@test.vn", "hash", "", Role.CUSTOMER); em.persist(customer);
        var cart = new Cart(customer); cart.add(p, 1); em.persist(cart); em.flush();
        mvc.perform(post("/admin/products/{id}/delete", p.getId()).with(user("admin").roles("ADMIN")).with(csrf()).param("version", "0"))
            .andExpect(redirectedUrl("/staff/products?status=ALL"))
            .andExpect(flash().attribute("error", "Sản phẩm đã có dữ liệu liên quan nên chỉ có thể ẩn: đang có trong giỏ hàng."));
        assertThat(products.existsById(p.getId())).isTrue();
    }

    @Test void hiddenProductsHaveValidActionsAndPrivateDetail() throws Exception {
        var p = product(); p.hide(); products.flush();
        String staff = mvc.perform(get("/staff/products").param("status", "HIDDEN").with(user("staff").roles("STAFF")))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(staff).contains("Hiển thị lại", "badge-product", "/staff/products/" + p.getId() + "\"")
            .doesNotContain("/" + p.getId() + "/hide", "Xóa vĩnh viễn");
        String admin = mvc.perform(get("/staff/products").param("status", "HIDDEN").with(user("admin").roles("ADMIN")))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(admin).contains("/admin/products/" + p.getId() + "/delete", "Xóa vĩnh viễn");
        mvc.perform(get("/staff/products/{id}", p.getId()).with(user("staff").roles("STAFF"))).andExpect(status().isOk());
        for (String role : new String[]{"GUEST", "CUSTOMER"}) {
            mvc.perform(actor(get("/products/{id}", p.getId()), role)).andExpect(status().isNotFound());
            mvc.perform(actor(get("/staff/products/{id}", p.getId()), role)).andExpect(status().is(role.equals("GUEST") ? 302 : 403));
            String catalog = mvc.perform(actor(get("/products").param("q", "Mướp"), role))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
            assertThat(catalog).doesNotContain("Mèo &lt;b&gt;Mướp&lt;/b&gt;");
        }
        mvc.perform(post("/staff/products/{id}/show", p.getId()).with(user("staff").roles("STAFF")).with(csrf())
                .param("version", Long.toString(p.getVersion())).param("active", "false"))
            .andExpect(flash().attribute("success", "Đã hiển thị lại sản phẩm Mèo <b>Mướp</b>."));
        mvc.perform(get("/products/{id}", p.getId())).andExpect(status().isOk());
        assertThat(mvc.perform(get("/products").param("q", "Mướp")).andReturn().getResponse().getContentAsString())
            .contains("Mèo &lt;b&gt;Mướp&lt;/b&gt;");
    }

    @Test void defaultsInvalidFilterAndPreservesPaginationFilter() throws Exception {
        var p = product(); p.hide(); products.flush();
        for (String filter : new String[]{"", "WRONG", "hidden"}) {
            var result = mvc.perform(get("/staff/products").param("status", filter).with(user("staff").roles("STAFF")))
                .andExpect(status().isOk()).andExpect(model().attribute("visibility", ProductVisibility.ACTIVE)).andReturn();
            assertThat(result.getResponse().getContentAsString()).doesNotContain("Mèo &lt;b&gt;Mướp&lt;/b&gt;");
        }
        for (int i = 0; i < 12; i++) { var more = product(); more.hide(); }
        String html = mvc.perform(get("/staff/products").param("status", "HIDDEN").param("q", "Mướp").param("group", "PET")
                .with(user("staff").roles("STAFF"))).andReturn().getResponse().getContentAsString();
        assertThat(html).containsPattern("href=\"[^\"]*page=1[^\"]*status=HIDDEN");
    }

    @ParameterizedTest @ValueSource(strings = {"hide", "show"})
    void replayingSuccessfulVisibilityRequestKeepsVersionAndReportsCurrentState(String action) throws Exception {
        var p = product();
        if (action.equals("show")) { p.hide(); products.flush(); }
        long before = p.getVersion();
        for (int attempt = 0; attempt < 2; attempt++) {
            String message = attempt == 0
                ? (action.equals("hide") ? "Đã ẩn sản phẩm " : "Đã hiển thị lại sản phẩm ") + p.getName() + "."
                : (action.equals("hide") ? "Sản phẩm đã được ẩn rồi" : "Sản phẩm đang được hiển thị");
            mvc.perform(post("/staff/products/{id}/" + action, p.getId()).with(user("staff").roles("STAFF"))
                    .with(csrf()).param("version", Long.toString(before)))
                .andExpect(redirectedUrl(action.equals("hide") ? "/staff/products" : "/staff/products?status=HIDDEN"))
                .andExpect(flash().attribute("success", message)).andExpect(flash().attributeCount(1));
            assertThat(p.getVersion()).isEqualTo(before + 1);
        }
        assertThat(p.isActive()).isEqualTo(action.equals("show"));
    }

    @ParameterizedTest @ValueSource(strings = {"hide", "show"})
    void staleVisibilityUsesGlobalVietnameseConflictHandler(String action) throws Exception {
        var p = product(); if (action.equals("show")) p.hide();
        var form = p.toForm(); form.setName("Đã cập nhật"); p.updateCatalog(form); products.flush();
        mvc.perform(post("/staff/products/{id}/" + action, p.getId()).with(user("staff").roles("STAFF"))
                .with(csrf()).param("version", "0"))
            .andExpect(status().isConflict()).andExpect(content().string(org.hamcrest.Matchers.containsString("Dữ liệu đã được thay đổi, vui lòng tải lại trang")));
    }
}
