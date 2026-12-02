package com.petcare;

import com.petcare.config.LoyaltyProperties;
import com.petcare.domain.*;
import com.petcare.dto.AccountForm;
import com.petcare.repository.*;
import com.petcare.service.*;
import jakarta.validation.ConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import java.util.concurrent.*;
import static org.assertj.core.api.Assertions.*;

/** Hai giao dịch độc lập dùng cùng phiên bản: chỉ một ghi thành công, không ghi đè trường khác. */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:account_concurrency;MODE=MSSQLServer;DB_CLOSE_DELAY=-1")
@ActiveProfiles("test")
class AccountConcurrencyTest {
    @Autowired AccountService service;
    @Autowired UserRepository users;
    @Autowired LoyaltyAccountRepository loyalty;
    @Autowired LoyaltyAccounts accounts;
    @Autowired LoyaltyProperties properties;
    @Autowired PlatformTransactionManager transactions;

    private void login(String email) {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(email, "unused",
            AuthorityUtils.createAuthorityList("ROLE_CUSTOMER")));
    }
    private AccountForm form(String name, long revision) {
        var form = new AccountForm(); form.setFullName(name); form.setPhone("0901234567"); form.setProfileRevision(revision); return form;
    }
    @Test void simultaneousSavesCannotSilentlyOverwriteEachOther() throws Exception {
        var user = users.saveAndFlush(new User("Trước khi sửa", "concurrent-account@test.vn", "unchanged-hash", null, Role.CUSTOMER));
        var ready = new CountDownLatch(2); var start = new CountDownLatch(1);
        try (var pool = Executors.newFixedThreadPool(2)) {
            java.util.List<Future<String>> results = new java.util.ArrayList<>();
            for (String name : new String[]{"Phiên thứ nhất", "Phiên thứ hai"}) results.add(pool.submit(() -> {
                login(user.getEmail()); ready.countDown();
                try {
                    if (!start.await(10, TimeUnit.SECONDS)) throw new AssertionError("Hết thời gian chờ khởi chạy.");
                    service.updateMine(form(name, 0)); return name;
                } catch (ProfileConflictException ex) { return "conflict"; }
                finally { SecurityContextHolder.clearContext(); }
            }));
            assertThat(ready.await(10, TimeUnit.SECONDS)).isTrue(); start.countDown();
            var outcomes = java.util.List.of(results.get(0).get(20, TimeUnit.SECONDS), results.get(1).get(20, TimeUnit.SECONDS));
            assertThat(outcomes).containsOnlyOnce("conflict");
            var saved = users.findById(user.getId()).orElseThrow();
            assertThat(outcomes).contains(saved.getFullName());
            assertThat(saved.getProfileRevision()).isEqualTo(1);
            assertThat(saved.getPassword()).isEqualTo("unchanged-hash");
            assertThat(saved.getRole()).isEqualTo(Role.CUSTOMER);
        }
    }
    @Test void loyaltyChangesDoNotInvalidateProfileFormOrGetOverwritten() {
        var user = users.saveAndFlush(new User("Khách tích điểm", "profile-loyalty@test.vn", "unchanged-hash", null, Role.CUSTOMER));
        login(user.getEmail());
        try {
            var form = AccountForm.from(service.mine());
            new TransactionTemplate(transactions).executeWithoutResult(status -> accounts.locked(user.getId()).credit(2100, properties));
            form.setFullName("Tên vừa cập nhật"); service.updateMine(form);
            assertThat(service.mine().fullName()).isEqualTo("Tên vừa cập nhật");
            assertThat(service.mine().currentPoints()).isEqualTo(2100);
            assertThat(loyalty.findByCustomerId(user.getId()).orElseThrow().getTotalPoints()).isEqualTo(2100);
            assertThat(users.findById(user.getId()).orElseThrow().getProfileRevision()).isEqualTo(1);
        } finally { SecurityContextHolder.clearContext(); }
    }
    @Test void serviceEnforcesValidationEvenWithoutController() {
        var user = users.saveAndFlush(new User("Khách kiểm tra", "service-profile@test.vn", "unchanged-hash", null, Role.CUSTOMER));
        login(user.getEmail());
        try {
            var invalid = form("  ", 0); invalid.setPhone("090+abc"); invalid.setWard("Phường Hạ Đình");
            assertThatThrownBy(() -> service.updateMine(invalid)).isInstanceOf(ConstraintViolationException.class);
            assertThat(users.findById(user.getId()).orElseThrow().getFullName()).isEqualTo("Khách kiểm tra");
        } finally { SecurityContextHolder.clearContext(); }
    }
}
