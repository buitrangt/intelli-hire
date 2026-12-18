package org.intellihireinterview.migration;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import javax.sql.DataSource;
import java.util.HashSet;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Testcontainers
class FlywayMigrationTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:15-alpine");

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry r) {
        r.add("spring.datasource.url", postgres::getJdbcUrl);
        r.add("spring.datasource.username", postgres::getUsername);
        r.add("spring.datasource.password", postgres::getPassword);
        r.add("spring.kafka.bootstrap-servers", () -> "localhost:9999");
    }

    @Autowired DataSource dataSource;

    @Test
    void allTablesExistAfterMigration() throws Exception {
        try (var conn = dataSource.getConnection();
             var rs = conn.getMetaData().getTables(null, "interviews", "%", new String[]{"TABLE"})) {
            var tables = new HashSet<String>();
            while (rs.next()) tables.add(rs.getString("TABLE_NAME").toLowerCase());
            assertThat(tables).contains("interview_sessions", "question_logs", "user_answers_raw");
        }
    }

    @Test
    void sessionHasResumeAndJdColumnsAndQuestionIdIsNullable() throws Exception {
        try (var conn = dataSource.getConnection()) {
            var cols = new HashSet<String>();
            try (var rs = conn.getMetaData().getColumns(null, "interviews", "interview_sessions", "%")) {
                while (rs.next()) cols.add(rs.getString("COLUMN_NAME").toLowerCase());
            }
            assertThat(cols).contains("resume_id", "jd_analysis_id");
            try (var rs = conn.getMetaData().getColumns(null, "interviews", "question_logs", "question_id")) {
                assertThat(rs.next()).isTrue();
                assertThat(rs.getString("IS_NULLABLE")).isEqualTo("YES");
            }
            try (var rs = conn.getMetaData().getColumns(null, "interviews", "question_logs", "skill_name")) {
                assertThat(rs.next()).isTrue();
                assertThat(rs.getString("IS_NULLABLE")).isEqualTo("YES");
                assertThat(rs.getInt("COLUMN_SIZE")).isEqualTo(255);
            }
        }
    }
}
