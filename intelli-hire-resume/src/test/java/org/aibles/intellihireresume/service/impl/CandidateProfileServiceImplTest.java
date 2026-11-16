package org.aibles.intellihireresume.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.aibles.intellihireresume.dto.response.CandidateProfileResponse;
import org.aibles.intellihireresume.entity.Resume;
import org.aibles.intellihireresume.entity.ResumeExperience;
import org.aibles.intellihireresume.entity.ResumeReview;
import org.aibles.intellihireresume.entity.ResumeReview.ClaimCheck;
import org.aibles.intellihireresume.entity.ResumeSkill;
import org.aibles.intellihireresume.entity.ResumeSkillProfile;
import org.aibles.intellihireresume.entity.Skill;
import org.aibles.intellihireresume.entity.enums.ClaimVerdict;
import org.aibles.intellihireresume.entity.enums.CodeLevel;
import org.aibles.intellihireresume.entity.enums.ExperienceType;
import org.aibles.intellihireresume.entity.enums.SeniorityLevel;
import org.aibles.intellihireresume.entity.enums.SkillType;
import org.aibles.intellihireresume.exception.ErrorCode;
import org.aibles.intellihireresume.repository.ResumeEducationRepository;
import org.aibles.intellihireresume.repository.ResumeExperienceRepository;
import org.aibles.intellihireresume.repository.ResumeRepository;
import org.aibles.intellihireresume.repository.ResumeReviewRepository;
import org.aibles.intellihireresume.repository.ResumeSkillProfileRepository;
import org.aibles.intellihireresume.repository.ResumeSkillRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CandidateProfileServiceImplTest {

    private static final String USER = "u1";
    private static final String RESUME = "r1";

    @Mock ResumeRepository resumeRepository;
    @Mock ResumeSkillProfileRepository profileRepository;
    @Mock ResumeSkillRepository resumeSkillRepository;
    @Mock ResumeExperienceRepository experienceRepository;
    @Mock ResumeEducationRepository educationRepository;
    @Mock ResumeReviewRepository reviewRepository;
    @InjectMocks CandidateProfileServiceImpl service;

    private void owned() {
        Resume resume = new Resume();
        resume.setTitle("Unity CV");
        when(resumeRepository.findByIdAndUserIdAndActiveTrue(RESUME, USER)).thenReturn(Optional.of(resume));
    }

    @Test
    void combinesProfileSkillsExperiencesAndReviewDigest() {
        owned();
        when(profileRepository.findByResumeId(RESUME)).thenReturn(Optional.of(ResumeSkillProfile.builder()
                .seniority(SeniorityLevel.INTERN).yearsEstimated(BigDecimal.ZERO).practiceMonths(7)
                .codeLevel(CodeLevel.INTERMEDIATE).summary("Unity intern").topSkills(List.of()).build()));
        Skill unity = Skill.builder().name("Unity").type(SkillType.TECHNICAL).category("Game").build();
        when(resumeSkillRepository.findByResumeIdOrderByPrimaryDescCreatedAtAsc(RESUME)).thenReturn(List.of(
                ResumeSkill.builder().skill(unity).confidenceScore(new BigDecimal("0.9")).primary(true).build()));
        ResumeExperience project = ResumeExperience.builder().company("PuzzleOrange").title("Personal project")
                .startDate(LocalDate.of(2024, 6, 1)).build();
        project.setType(ExperienceType.PERSONAL_PROJECT);
        when(experienceRepository.findByResumeIdOrderByStartDateDesc(RESUME)).thenReturn(List.of(project));
        when(educationRepository.findByResumeIdOrderByStartYearDesc(RESUME)).thenReturn(List.of());
        ClaimCheck fsm = new ClaimCheck("Built an FSM", "u/2D", ClaimVerdict.NOT_FOUND, "Monster.cs only chases");
        when(reviewRepository.findByResumeId(RESUME)).thenReturn(Optional.of(ResumeReview.builder()
                .overallScore(new BigDecimal("7.5")).weaknesses(List.of("FSM claim")).claimChecks(List.of(fsm)).build()));

        CandidateProfileResponse p = service.get(USER, RESUME);

        assertThat(p.title()).isEqualTo("Unity CV");
        assertThat(p.seniority()).isEqualTo(SeniorityLevel.INTERN);
        assertThat(p.practiceMonths()).isEqualTo(7);
        assertThat(p.codeLevel()).isEqualTo(CodeLevel.INTERMEDIATE);
        assertThat(p.skills()).singleElement().satisfies(s -> {
            assertThat(s.name()).isEqualTo("Unity");
            assertThat(s.category()).isEqualTo("Game");
            assertThat(s.primary()).isTrue();
        });
        assertThat(p.experiences()).singleElement().extracting("type").isEqualTo(ExperienceType.PERSONAL_PROJECT);
        assertThat(p.review().claimChecks()).containsExactly(fsm);
    }

    @Test
    void noReviewYet_reviewIsNull() {
        owned();
        when(profileRepository.findByResumeId(RESUME)).thenReturn(Optional.of(ResumeSkillProfile.builder()
                .seniority(SeniorityLevel.JUNIOR).topSkills(List.of()).build()));
        when(reviewRepository.findByResumeId(RESUME)).thenReturn(Optional.empty());

        assertThat(service.get(USER, RESUME).review()).isNull();
    }

    @Test
    void notParsedYet_isPrf001_otherUser_isRes001() {
        owned();
        when(profileRepository.findByResumeId(RESUME)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.get(USER, RESUME)).extracting("errorCode").isEqualTo(ErrorCode.PRF_001);

        when(resumeRepository.findByIdAndUserIdAndActiveTrue(RESUME, "intruder")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.get("intruder", RESUME)).extracting("errorCode").isEqualTo(ErrorCode.RES_001);
    }
}
