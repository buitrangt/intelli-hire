package org.intellihireinterview.repository;

import org.intellihireinterview.entity.InterviewSession;
import org.intellihireinterview.entity.QuestionLog;
import org.intellihireinterview.entity.enums.SessionStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers
@ActiveProfiles("test")
class InterviewSessionRepositoryTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:15-alpine");

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry r) {
        r.add("spring.datasource.url", postgres::getJdbcUrl);
        r.add("spring.datasource.username", postgres::getUsername);
        r.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired InterviewSessionRepository sessionRepo;
    @Autowired QuestionLogRepository questionLogRepo;

    @Test
    void findByUserId_returnsOnlyOwnSessions() {
        sessionRepo.save(InterviewSession.builder().userId("1").topic("Java").status(SessionStatus.CREATED).build());
        sessionRepo.save(InterviewSession.builder().userId("2").topic("Go").status(SessionStatus.CREATED).build());

        var results = sessionRepo.findByUserIdOrderByCreatedAtDesc("1");

        assertThat(results).hasSize(1);
        assertThat(results.get(0).getTopic()).isEqualTo("Java");
    }

    @Test
    void findByIdAndUserId_returnsEmptyForWrongUser() {
        var saved = sessionRepo.save(
            InterviewSession.builder().userId("1").topic("Java").status(SessionStatus.CREATED).build());

        assertThat(sessionRepo.findByIdAndUserId(saved.getId(), "999")).isEmpty();
    }

    @Test
    void savesSessionWithResumeAndJdAnalysisIds() {
        var saved = sessionRepo.saveAndFlush(InterviewSession.builder().userId("1").topic("CV")
            .status(SessionStatus.CREATED).resumeId("r-1").jdAnalysisId("a-1").build());

        var found = sessionRepo.findByIdAndUserId(saved.getId(), "1").orElseThrow();
        assertThat(found.getResumeId()).isEqualTo("r-1");
        assertThat(found.getJdAnalysisId()).isEqualTo("a-1");
    }

    @Test
    void savesQuestionLogWithoutQuestionId() {
        var session = sessionRepo.saveAndFlush(
            InterviewSession.builder().userId("1").topic("CV").status(SessionStatus.CREATED).build());

        var log = questionLogRepo.saveAndFlush(QuestionLog.builder().session(session)
            .questionText("Explain Kafka consumer groups").questionOrder(1).build());

        assertThat(log.getId()).isNotNull();
        assertThat(log.getQuestionId()).isNull();
    }
}
