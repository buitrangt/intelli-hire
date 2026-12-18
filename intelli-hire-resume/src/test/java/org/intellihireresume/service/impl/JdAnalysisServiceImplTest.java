package org.intellihireresume.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.intellihireresume.dto.response.CandidateProfileResponse;
import org.intellihireresume.dto.response.JdAnalysisResponse;
import org.intellihireresume.dto.response.PracticeProfileResponse;
import org.intellihireresume.entity.JdAnalysis;
import org.intellihireresume.entity.JdAnalysis.PracticeItem;
import org.intellihireresume.entity.JobDescription;
import org.intellihireresume.entity.Resume;
import org.intellihireresume.entity.enums.JdAnalysisStatus;
import org.intellihireresume.entity.enums.JdStatus;
import org.intellihireresume.exception.BaseException;
import org.intellihireresume.exception.ErrorCode;
import org.intellihireresume.mapper.JdAnalysisMapper;
import org.intellihireresume.repository.JdAnalysisRepository;
import org.intellihireresume.repository.JobDescriptionRepository;
import org.intellihireresume.repository.ResumeRepository;
import org.intellihireresume.service.CandidateProfileService;
import org.intellihireresume.service.parse.ParseJobQueuedEvent;
import org.intellihireresume.service.parse.QueuedWorkType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

@ExtendWith(MockitoExtension.class)
class JdAnalysisServiceImplTest {

    private static final String USER = "u1";
    private static final String JD = "jd1";
    private static final String CV = "r1";
    private static final String ANALYSIS = "a1";
    private static final JobDescription.Requirements REQ = new JobDescription.Requirements("Backend", "MID",
            List.of(new JobDescription.SkillRequirement("Java", 2)), List.of(), List.of(), null, "en");

    @Mock JdAnalysisRepository analysisRepository;
    @Mock JobDescriptionRepository jdRepository;
    @Mock ResumeRepository resumeRepository;
    @Mock CandidateProfileService candidateProfileService;
    @Mock JdAnalysisMapper analysisMapper;
    @Mock ApplicationEventPublisher events;
    @InjectMocks JdAnalysisServiceImpl service;

    private JobDescription ownedJd(JdStatus status) {
        JobDescription jd = JobDescription.builder().userId(USER).title("Backend Java").companyName("FPT")
                .rawText("text").status(status).requirements(status == JdStatus.PARSED ? REQ : null).build();
        jd.setId(JD);
        lenient().when(jdRepository.findByIdAndUserIdAndStatusNot(JD, USER, JdStatus.DELETED)).thenReturn(Optional.of(jd));
        lenient().when(jdRepository.findById(JD)).thenReturn(Optional.of(jd));
        return jd;
    }

    private void ownedResume(String rawText) {
        Resume r = Resume.builder().userId(USER).title("CV").rawText(rawText).build();
        r.setId(CV);
        when(resumeRepository.findByIdAndUserIdAndActiveTrue(CV, USER)).thenReturn(Optional.of(r));
    }

    private JdAnalysis ownedAnalysis(JdAnalysisStatus status) {
        JdAnalysis a = JdAnalysis.builder().userId(USER).jobDescriptionId(JD).resumeId(CV).status(status)
                .matchScore(new BigDecimal("62.5"))
                .practicePlan(List.of(new PracticeItem("Kafka", "Kafka consumers", 1, "Missing must-have",
                        List.of("technical"), "MEDIUM")))
                .build();
        a.setId(ANALYSIS);
        when(analysisRepository.findByIdAndUserId(ANALYSIS, USER)).thenReturn(Optional.of(a));
        return a;
    }

    @Test
    void create_parsedJdAndCvWithText_queuesAnalysis() {
        ownedJd(JdStatus.PARSED);
        ownedResume("Java developer, 3 years");
        when(analysisRepository.save(any())).thenAnswer(inv -> {
            JdAnalysis a = inv.getArgument(0);
            a.setId(ANALYSIS);
            return a;
        });
        when(analysisMapper.toResponse(any())).thenReturn(mock(JdAnalysisResponse.class));

        service.create(USER, JD, CV);

        ArgumentCaptor<JdAnalysis> captor = ArgumentCaptor.forClass(JdAnalysis.class);
        verify(analysisRepository).save(captor.capture());
        assertThat(captor.getValue().getUserId()).isEqualTo(USER);
        assertThat(captor.getValue().getStatus()).isEqualTo(JdAnalysisStatus.QUEUED);
        verify(events).publishEvent(new ParseJobQueuedEvent(ANALYSIS, QueuedWorkType.ANALYZE_MATCH));
    }

    @Test
    void create_otherUsersJd_throwsJd001() {
        when(jdRepository.findByIdAndUserIdAndStatusNot(JD, "intruder", JdStatus.DELETED)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.create("intruder", JD, CV))
                .isInstanceOf(BaseException.class).extracting("errorCode").isEqualTo(ErrorCode.JD_001);
        verify(analysisRepository, never()).save(any());
    }

    @Test
    void create_otherUsersResume_throwsRes001NotFound() {
        ownedJd(JdStatus.PARSED);
        when(resumeRepository.findByIdAndUserIdAndActiveTrue("someone-elses-cv", USER)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.create(USER, JD, "someone-elses-cv"))
                .isInstanceOf(BaseException.class).extracting("errorCode").isEqualTo(ErrorCode.RES_001);
        assertThat(ErrorCode.RES_001.getStatus().value()).isEqualTo(404);
        verify(analysisRepository, never()).save(any());
    }

    @Test
    void create_jdNotParsed_throwsJd002() {
        ownedJd(JdStatus.PARSING);
        ownedResume("Java");

        assertThatThrownBy(() -> service.create(USER, JD, CV))
                .isInstanceOf(BaseException.class).extracting("errorCode").isEqualTo(ErrorCode.JD_002);
    }

    @Test
    void create_cvWithoutText_throwsJd005() {
        ownedJd(JdStatus.PARSED);
        ownedResume("  ");

        assertThatThrownBy(() -> service.create(USER, JD, CV))
                .isInstanceOf(BaseException.class).extracting("errorCode").isEqualTo(ErrorCode.JD_005);
        verifyNoInteractions(events);
    }

    @Test
    void list_otherUsersJd_throwsJd001() {
        when(jdRepository.findByIdAndUserIdAndStatusNot(JD, "intruder", JdStatus.DELETED)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.listForJobDescription("intruder", JD))
                .isInstanceOf(BaseException.class).extracting("errorCode").isEqualTo(ErrorCode.JD_001);
    }

    @Test
    void get_otherUsersAnalysis_throwsJd007() {
        when(analysisRepository.findByIdAndUserId(ANALYSIS, "intruder")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.get("intruder", ANALYSIS))
                .isInstanceOf(BaseException.class).extracting("errorCode").isEqualTo(ErrorCode.JD_007);
    }

    @Test
    void practiceProfile_notCompleted_throwsJd008() {
        ownedAnalysis(JdAnalysisStatus.RUNNING);

        assertThatThrownBy(() -> service.practiceProfile(USER, ANALYSIS))
                .isInstanceOf(BaseException.class).extracting("errorCode").isEqualTo(ErrorCode.JD_008);
    }

    @Test
    void practiceProfile_completed_returnsPlanRequirementsAndCandidate() {
        ownedAnalysis(JdAnalysisStatus.COMPLETED);
        ownedJd(JdStatus.PARSED);
        CandidateProfileResponse candidate = mock(CandidateProfileResponse.class);
        when(candidateProfileService.get(USER, CV)).thenReturn(candidate);

        PracticeProfileResponse p = service.practiceProfile(USER, ANALYSIS);

        assertThat(p.jobTitle()).isEqualTo("Backend Java");
        assertThat(p.requirements()).isEqualTo(REQ);
        assertThat(p.practicePlan()).extracting(PracticeItem::skill).containsExactly("Kafka");
        assertThat(p.candidate()).isSameAs(candidate);
    }

    @Test
    void practiceProfile_completed_includesMatchedSkillsSoQuestionsCanProbeStrengths() {
        JdAnalysis a = ownedAnalysis(JdAnalysisStatus.COMPLETED);
        a.setMatchedSkills(List.of(new JdAnalysis.MatchedSkill("Java", "3 years of Spring Boot")));
        ownedJd(JdStatus.PARSED);
        when(candidateProfileService.get(USER, CV)).thenReturn(mock(CandidateProfileResponse.class));

        PracticeProfileResponse p = service.practiceProfile(USER, ANALYSIS);

        assertThat(p.matchedSkills()).extracting(JdAnalysis.MatchedSkill::skill).containsExactly("Java");
        assertThat(p.matchedSkills().get(0).evidence()).isEqualTo("3 years of Spring Boot");
    }

    @Test
    void practiceProfile_cvNeverParsed_hasNoCandidate() {
        ownedAnalysis(JdAnalysisStatus.COMPLETED);
        ownedJd(JdStatus.PARSED);
        when(candidateProfileService.get(USER, CV)).thenThrow(new BaseException(ErrorCode.PRF_001));

        assertThat(service.practiceProfile(USER, ANALYSIS).candidate()).isNull();
    }

    @Test
    void practiceProfile_otherUsersAnalysis_throwsJd007() {
        when(analysisRepository.findByIdAndUserId(ANALYSIS, "intruder")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.practiceProfile("intruder", ANALYSIS))
                .isInstanceOf(BaseException.class).extracting("errorCode").isEqualTo(ErrorCode.JD_007);
    }
}
