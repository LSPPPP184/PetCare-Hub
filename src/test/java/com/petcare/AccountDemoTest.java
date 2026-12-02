package com.petcare;

import com.petcare.config.AccountDemoSeeder;
import com.petcare.dto.AccountForm;
import com.petcare.repository.UserRepository;
import com.petcare.service.AccountService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import static org.assertj.core.api.Assertions.*;

/** Seed sau runner, nhận diện bằng email ổn định và không ghi lại hồ sơ đã sửa/xóa. */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:account_demo;MODE=MSSQLServer;DB_CLOSE_DELAY=-1")
@ActiveProfiles({"test", "demo"}) @Transactional
class AccountDemoTest {
    @Autowired UserRepository users;
    @Autowired AccountDemoSeeder seeder;
    @Autowired AccountService accounts;
    @Autowired EntityManager em;

    @Test void sampleRolesHaveUnicodeProfilesAndSomeCustomersRemainIncomplete() {
        long count = users.count();
        for (String role : new String[]{"customer", "staff", "admin"}) {
            var sample = users.findByEmail(role + "@petcare.vn").orElseThrow();
            assertThat(sample.getPhone()).isNotBlank();
            assertThat(sample.getAddress().isComplete()).isTrue();
            assertThat(sample.getWard()).isEqualTo("Phường Hạ Đình");
            assertThat(sample.getCity()).isEqualTo("Thành phố Hà Nội");
        }
        assertThat(users.findByEmail("loyalty.bronze@petcare.vn").orElseThrow().getAddress().isComplete()).isTrue();
        assertThat(users.findByEmail("loyalty.silver@petcare.vn").orElseThrow().getAddress().isComplete()).isTrue();
        assertThat(users.findByEmail("loyalty.gold@petcare.vn").orElseThrow().getAddress().isEmpty()).isTrue();
        assertThat(users.findByEmail("loyalty.platinum@petcare.vn").orElseThrow().getPhone()).isBlank();
        seeder.seed(); seeder.seed(); em.flush(); em.clear();
        assertThat(users.count()).isEqualTo(count);
        assertThat(users.findByEmail("customer@petcare.vn").orElseThrow().getProfileRevision()).isEqualTo(1);
    }
    @Test @WithMockUser(username = "customer@petcare.vn", roles = "CUSTOMER")
    void repeatedSeedPreservesUserEditsIncludingExplicitlyClearedOptionalFields() {
        long count = users.count();
        var form = AccountForm.from(accounts.mine());
        form.setFullName("Nguyễn Văn Đạt"); form.setPhone(""); form.setStreet(""); form.setWard(""); form.setDistrict(""); form.setCity("");
        accounts.updateMine(form); seeder.seed(); seeder.seed(); em.clear();
        var updated = users.findByEmail("customer@petcare.vn").orElseThrow();
        assertThat(updated.getFullName()).isEqualTo("Nguyễn Văn Đạt"); assertThat(updated.getPhone()).isNull();
        assertThat(updated.getAddress().isEmpty()).isTrue(); assertThat(updated.getProfileRevision()).isEqualTo(2);
        assertThat(users.count()).isEqualTo(count);
    }
    @Test void legacyChangesBeforeProfileFeatureAreNotOverwritten() {
        var id = users.findByEmail("customer@petcare.vn").orElseThrow().getId();
        em.createNativeQuery("update users set full_name = :name, phone = :phone, street = null, ward = null, district = null, city = null, profile_revision = null where id = :id")
            .setParameter("name", "Tên khách đã tự sửa").setParameter("phone", "0987654321").setParameter("id", id).executeUpdate(); em.clear();
        seeder.seed(); em.clear();
        var legacy = users.findById(id).orElseThrow();
        assertThat(legacy.getFullName()).isEqualTo("Tên khách đã tự sửa");
        assertThat(legacy.getPhone()).isEqualTo("0987654321");
        assertThat(legacy.getAddress().isEmpty()).isTrue();
        assertThat(legacy.getProfileRevision()).isNull();
    }
}
