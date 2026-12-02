package com.petcare;

import com.petcare.domain.User;
import com.petcare.repository.UserRepository;
import jakarta.persistence.EntityManager;
import org.hibernate.boot.MetadataSources;
import org.hibernate.boot.registry.StandardServiceRegistryBuilder;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import static org.assertj.core.api.Assertions.*;

/** Hibernate update trên bảng cũ và DDL dialect SQL Server, không giả vờ đã kết nối SQL Server thật. */
@SpringBootTest(properties = {"spring.datasource.url=jdbc:h2:mem:account_schema;MODE=MSSQLServer;DB_CLOSE_DELAY=-1",
    "spring.jpa.hibernate.ddl-auto=update", "spring.sql.init.mode=always",
    "spring.sql.init.schema-locations=classpath:schema/users-before-account.sql"})
@ActiveProfiles("test")
class AccountSchemaTest {
    @Autowired UserRepository users;
    @Autowired JdbcTemplate jdbc;
    @Autowired EntityManager em;

    @Test @Transactional void startupKeepsOldDataAndAddsOnlyNullableProfileColumns() {
        for (String column : new String[]{"STREET", "WARD", "DISTRICT", "CITY", "PROFILE_REVISION"})
            assertThat(jdbc.queryForObject("select is_nullable from information_schema.columns where table_name='USERS' and column_name=?", String.class, column)).isEqualTo("YES");
        var old = users.findById(9301L).orElseThrow();
        assertThat(old.getFullName()).isEqualTo("Nguyễn Văn Đạt");
        assertThat(old.getAddress().isEmpty()).isTrue();
        assertThat(old.getProfileRevision()).isNull();
        assertThat(old.getPhone()).isNull();
        assertThat(users.updateProfile(old.getId(), 0, old.getFullName(), "0901234567", "12 Nguyễn Trãi", "Phường Hạ Đình", "Quận Thanh Xuân", "Thành phố Hà Nội")).isEqualTo(1);
        em.clear();
        var updated = users.findById(9301L).orElseThrow();
        assertThat(updated.getWard()).isEqualTo("Phường Hạ Đình");
        assertThat(updated.getCity()).isEqualTo("Thành phố Hà Nội");
        assertThat(updated.getEmail()).isEqualTo("legacy-account@test.vn");
        assertThat(updated.getPassword()).isEqualTo("test-only-no-login");
        assertThat(users.count()).isEqualTo(1);
    }
    @Test void addedStringColumnsAreNullableNvarcharOnSqlServer() {
        var registry = new StandardServiceRegistryBuilder().applySetting("hibernate.dialect", "org.hibernate.dialect.SQLServerDialect")
            .applySetting("hibernate.boot.allow_jdbc_metadata_access", false).applySetting("hibernate.use_nationalized_character_data", true).build();
        try {
            var metadata = new MetadataSources(registry).addAnnotatedClass(User.class).buildMetadata();
            for (String field : new String[]{"street", "ward", "district", "city"}) {
                var column = metadata.getEntityBinding(User.class.getName()).getProperty(field).getColumns().getFirst();
                assertThat(column.isNullable()).isTrue();
                assertThat(column.getSqlType(metadata)).isEqualTo(field.equals("street") ? "nvarchar(200)" : "nvarchar(100)");
            }
            assertThat(metadata.getEntityBinding(User.class.getName()).getVersion()).isNull();
        } finally { StandardServiceRegistryBuilder.destroy(registry); }
    }
}
