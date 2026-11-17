package org.aibles.intellihireresume.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.aibles.intellihireresume.dto.github.RepoSnapshot;
import org.aibles.intellihireresume.entity.Resume;
import org.aibles.intellihireresume.entity.ResumeReview;
import org.aibles.intellihireresume.entity.ResumeReview.SectionScore;
import org.aibles.intellihireresume.entity.ResumeReview.Sections;
import org.aibles.intellihireresume.exception.BaseException;
import org.aibles.intellihireresume.exception.ErrorCode;
import org.aibles.intellihireresume.mapper.ResumeReviewMapper;
import org.aibles.intellihireresume.repository.ResumeRepository;
import org.aibles.intellihireresume.repository.ResumeReviewRepository;
import org.aibles.intellihireresume.service.ai.AiResumeReviewer;
import org.aibles.intellihireresume.service.github.GithubRepoReader;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ResumeReviewServiceImplTest {

    private static final String USER = "u1";
    private static final String RESUME = "r1";
    private static final SectionScore S = new SectionScore(new BigDecimal("7.0"), "ok");
    private static final AiResumeReviewer.Result RESULT = new AiResumeReviewer.Result(new BigDecimal("7.5"),
            new Sections(S, S, S, S, S), List.of("good"), List.of("weak"), List.of("fix"), List.of());

    @Mock ResumeRepository resumeRepository;
    @Mock ResumeReviewRepository reviewRepository;
    @Mock GithubRepoReader githubRepoReader;
    @Mock AiResumeReviewer reviewer;
    @Mock ResumeReviewMapper reviewMapper;
    @InjectMocks ResumeReviewServiceImpl service;

    private void resumeWithText(String text) {
        Resume resume = new Resume();
        resume.setRawText(text);
        when(resumeRepository.findByIdAndUserIdAndActiveTrue(RESUME, USER)).thenReturn(Optional.of(resume));
    }

    @Test
    void generate_readsGithub_reviews_andOverwritesTheOldReview() {
        resumeWithText("cv github.com/u/game");
        List<RepoSnapshot> repos = List.of(new RepoSnapshot("u/game", false, 1, List.of()));
        when(githubRepoReader.readLinkedRepos("cv github.com/u/game")).thenReturn(repos);
        when(reviewer.review("cv github.com/u/game", repos)).thenReturn(RESULT);
        ResumeReview old = ResumeReview.builder().resumeId(RESUME).overallScore(BigDecimal.ONE).build();
        when(reviewRepository.findByResumeId(RESUME)).thenReturn(Optional.of(old));
        when(reviewRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        service.generate(USER, RESUME);

        ArgumentCaptor<ResumeReview> saved = ArgumentCaptor.forClass(ResumeReview.class);
        verify(reviewRepository).save(saved.capture());
        assertThat(saved.getValue()).isSameAs(old);
        assertThat(old.getOverallScore()).isEqualByComparingTo("7.5");
        assertThat(old.getWeaknesses()).containsExactly("weak");
        assertThat(old.getClaimChecks()).isEmpty();
    }

    @Test
    void generate_noCvTextYet_isReview002_andCallsNoAi() {
        resumeWithText(" ");

        assertThatThrownBy(() -> service.generate(USER, RESUME)).extracting("errorCode").isEqualTo(ErrorCode.REVIEW_002);
        verifyNoInteractions(githubRepoReader, reviewer, reviewRepository);
    }

    @Test
    void generate_aiFails_keepsTheOldReview() {
        resumeWithText("cv");
        when(reviewer.review(any(), any())).thenThrow(new BaseException(ErrorCode.REVIEW_003));

        assertThatThrownBy(() -> service.generate(USER, RESUME)).extracting("errorCode").isEqualTo(ErrorCode.REVIEW_003);
        verify(reviewRepository, never()).save(any());
    }

    @Test
    void otherUsersResume_isRes001_andNoReviewYet_isReview001() {
        when(resumeRepository.findByIdAndUserIdAndActiveTrue(RESUME, "intruder")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.generate("intruder", RESUME)).extracting("errorCode").isEqualTo(ErrorCode.RES_001);
        assertThatThrownBy(() -> service.get("intruder", RESUME)).extracting("errorCode").isEqualTo(ErrorCode.RES_001);
        verifyNoInteractions(reviewer, reviewRepository);

        resumeWithText("cv");
        when(reviewRepository.findByResumeId(RESUME)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.get(USER, RESUME)).extracting("errorCode").isEqualTo(ErrorCode.REVIEW_001);
    }
}
