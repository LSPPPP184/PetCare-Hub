package com.petcare;

import com.petcare.config.AppointmentClockConfig;
import com.petcare.config.LoyaltyProperties;
import com.petcare.domain.*;
import com.petcare.repository.*;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;
import static org.assertj.core.api.Assertions.*;

/** Đếm SQL thật sau khi xóa persistence context; số truy vấn không tăng theo số khách. */
@DataJpaTest(properties = {"spring.datasource.url=jdbc:h2:mem:customer_directory;MODE=MSSQLServer;DB_CLOSE_DELAY=-1",
    "spring.jpa.properties.hibernate.generate_statistics=true", "logging.level.org.hibernate.engine.internal.StatisticalLoggingSessionEventListener=OFF"}, showSql = false)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test") @Import(AppointmentClockConfig.class)
class CustomerDirectoryRepositoryTest {
    @Autowired UserRepository users;
    @Autowired LoyaltyAccountRepository loyalty;
    @Autowired EntityManager em;
    @Autowired EntityManagerFactory emf;

    @Test void summaryJoinsPointsWithoutLoadingEntitiesOrAcquiringWriteLocks() {
        for (int i = 0; i < 25; i++) {
            var customer = users.saveAndFlush(new User("Khách " + i, "directory" + i + "@test.vn", "test-hash", null, Role.CUSTOMER));
            if (i % 2 == 0) {
                var account = new LoyaltyAccount(customer); account.credit(2100, new LoyaltyProperties()); loyalty.save(account);
            }
        }
        users.save(new User("Nhân viên", "directory-staff@test.vn", "test-hash", null, Role.STAFF));
        em.flush(); em.clear();
        var statistics = emf.unwrap(SessionFactory.class).getStatistics();
        statistics.clear();
        var one = users.searchCustomers("%directory%", PageRequest.of(0, 1));
        assertThat(one.getTotalElements()).isEqualTo(25);
        assertThat(one.getContent().getFirst().getTotalPoints()).isEqualTo(2100);
        assertThat(statistics.getPrepareStatementCount()).isEqualTo(2);
        assertThat(statistics.getEntityLoadCount()).isZero();
        statistics.clear(); em.clear();
        var twenty = users.searchCustomers("%directory%", PageRequest.of(0, 20));
        assertThat(twenty.getTotalElements()).isEqualTo(25);
        assertThat(twenty.getContent()).hasSize(20);
        assertThat(twenty.getContent().get(1).getTotalPoints()).isZero();
        assertThat(statistics.getPrepareStatementCount()).isEqualTo(2);
        assertThat(statistics.getEntityLoadCount()).isZero();
        assertThat(statistics.getCollectionLoadCount()).isZero();
        assertThat(statistics.getEntityUpdateCount()).isZero();
    }
}
