package org.intellihireresume.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import org.intellihireresume.dto.response.CompletedJdAnalysisResponse;
import org.intellihireresume.entity.JdAnalysis;
import org.intellihireresume.entity.JobDescription;
import org.intellihireresume.entity.enums.JdAnalysisStatus;
import org.intellihireresume.entity.enums.JdStatus;
import org.intellihireresume.mapper.JdAnalysisMapper;
import org.intellihireresume.repository.JdAnalysisRepository;
import org.intellihireresume.repository.JobDescriptionRepository;
import org.intellihireresume.repository.ResumeRepository;
import org.intellihireresume.service.CandidateProfileService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

@ExtendWith(MockitoExtension.class)
class JdAnalysisServiceImplCompletedTest {

    private static final String USER = "u1";
    private static final String CV = "r1";

    @Mock JdAnalysisRepository analysisRepository;
    @Mock JobDescriptionRepository jdRepository;
    @Mock ResumeRepository resumeRepository;
    @Mock CandidateProfileService candidateProfileService;
    @Mock JdAnalysisMapper analysisMapper;
    @Mock ApplicationEventPublisher events;
    @InjectMocks JdAnalysisServiceImpl service;

    private JdAnalysis analysis(String id, String jdId, String score) {
        JdAnalysis a = JdAnalysis.builder().userId(USER).jobDescriptionId(jdId).resumeId(CV)
                .status(JdAnalysisStatus.COMPLETED).matchScore(new BigDecimal(score)).build();
        a.setId(id);
        return a;
    }

    private JobDescription jd(String id, String title, String company, JdStatus status) {
        JobDescription jd = JobDescription.builder().userId(USER).title(title).companyName(company)
                .rawText("t").status(status).build();
        jd.setId(id);
        return jd;
    }

    @Test
    void returnsOnlyCompletedAnalysesOfThatCvWithJdTitleAndCompany() {
        when(analysisRepository.findByResumeIdAndUserIdAndStatusOrderByCreatedAtDesc(CV, USER,
                JdAnalysisStatus.COMPLETED)).thenReturn(List.of(analysis("a1", "j1", "72"), analysis("a2", "j2", "65")));
        when(jdRepository.findAllById(List.of("j1", "j2"))).thenReturn(List.of(
                jd("j2", "Java Intern", "VNG", JdStatus.PARSED), jd("j1", "Backend Dev", "FPT", JdStatus.PARSED)));

        List<CompletedJdAnalysisResponse> result = service.listCompletedForResume(USER, CV);

        assertThat(result).extracting(CompletedJdAnalysisResponse::analysisId).containsExactly("a1", "a2");
        assertThat(result.get(0).jobTitle()).isEqualTo("Backend Dev");
        assertThat(result.get(0).companyName()).isEqualTo("FPT");
        assertThat(result.get(0).jobDescriptionId()).isEqualTo("j1");
        assertThat(result.get(0).matchScore()).isEqualByComparingTo("72");
        assertThat(result.get(1).jobTitle()).isEqualTo("Java Intern");
    }

    @Test
    void returnsEmptyListWhenCvHasNoCompletedAnalysis() {
        when(analysisRepository.findByResumeIdAndUserIdAndStatusOrderByCreatedAtDesc(CV, USER,
                JdAnalysisStatus.COMPLETED)).thenReturn(List.of());

        assertThat(service.listCompletedForResume(USER, CV)).isEmpty();
    }

    @Test
    void skipsAnalysisWhoseJobDescriptionWasDeleted() {
        when(analysisRepository.findByResumeIdAndUserIdAndStatusOrderByCreatedAtDesc(CV, USER,
                JdAnalysisStatus.COMPLETED)).thenReturn(List.of(analysis("a1", "j1", "72"), analysis("a2", "j2", "65")));
        when(jdRepository.findAllById(List.of("j1", "j2"))).thenReturn(List.of(
                jd("j1", "Backend Dev", "FPT", JdStatus.PARSED), jd("j2", "Old", "X", JdStatus.DELETED)));

        assertThat(service.listCompletedForResume(USER, CV)).extracting(CompletedJdAnalysisResponse::analysisId)
                .containsExactly("a1");
    }
}
