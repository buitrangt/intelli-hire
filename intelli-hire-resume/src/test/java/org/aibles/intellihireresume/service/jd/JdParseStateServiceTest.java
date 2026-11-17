package org.aibles.intellihireresume.service.jd;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.Optional;
import org.aibles.intellihireresume.entity.JobDescription;
import org.aibles.intellihireresume.entity.JobDescription.Requirements;
import org.aibles.intellihireresume.entity.enums.JdStatus;
import org.aibles.intellihireresume.repository.JobDescriptionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class JdParseStateServiceTest {

    private static final String JD = "jd1";
    private static final Requirements REQ = new Requirements("Dev", null, List.of(), List.of(), List.of("x"), null, null);

    @Mock JobDescriptionRepository jdRepository;
    @InjectMocks JdParseStateService state;

    private JobDescription jd(JdStatus status) {
        JobDescription jd = JobDescription.builder().rawText("text").status(status).build();
        when(jdRepository.findById(JD)).thenReturn(Optional.of(jd));
        return jd;
    }

    @Test
    void claim_lost_returnsEmpty() {
        when(jdRepository.claim(eq(JD), any(), eq(JdStatus.UPLOADED), eq(JdStatus.PARSING))).thenReturn(0);

        assertThat(state.claim(JD)).isEmpty();
    }

    @Test
    void claim_won_returnsText() {
        when(jdRepository.claim(eq(JD), any(), eq(JdStatus.UPLOADED), eq(JdStatus.PARSING))).thenReturn(1);
        jd(JdStatus.PARSING);

        assertThat(state.claim(JD)).contains("text");
    }

    @Test
    void parsed_whileParsing_storesResult() {
        JobDescription jd = jd(JdStatus.PARSING);

        state.parsed(JD, REQ);

        assertThat(jd.getStatus()).isEqualTo(JdStatus.PARSED);
        assertThat(jd.getRequirements()).isEqualTo(REQ);
    }

    @Test
    void parsed_afterDelete_keepsDeleted() {
        JobDescription jd = jd(JdStatus.DELETED);

        state.parsed(JD, REQ);

        assertThat(jd.getStatus()).isEqualTo(JdStatus.DELETED);
        assertThat(jd.getRequirements()).isNull();
    }

    @Test
    void fail_whileParsing_storesReason() {
        JobDescription jd = jd(JdStatus.PARSING);

        state.fail(JD, "AI request failed");

        assertThat(jd.getStatus()).isEqualTo(JdStatus.FAILED);
        assertThat(jd.getErrorMessage()).isEqualTo("AI request failed");
    }
}
