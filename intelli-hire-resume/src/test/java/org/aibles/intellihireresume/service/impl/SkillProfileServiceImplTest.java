package org.aibles.intellihireresume.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.aibles.intellihireresume.dto.request.UpdateSkillProfileRequest;
import org.aibles.intellihireresume.entity.Resume;
import org.aibles.intellihireresume.entity.ResumeExperience;
import org.aibles.intellihireresume.entity.ResumeSkill;
import org.aibles.intellihireresume.entity.ResumeSkillProfile;
import org.aibles.intellihireresume.entity.Skill;
import org.aibles.intellihireresume.entity.enums.CodeLevel;
import org.aibles.intellihireresume.entity.enums.SeniorityLevel;
import org.aibles.intellihireresume.entity.enums.SkillType;
import org.aibles.intellihireresume.exception.ErrorCode;
import org.aibles.intellihireresume.mapper.SkillProfileMapper;
import org.aibles.intellihireresume.repository.ResumeEducationRepository;
import org.aibles.intellihireresume.repository.ResumeExperienceRepository;
import org.aibles.intellihireresume.repository.ResumeRepository;
import org.aibles.intellihireresume.repository.ResumeSkillProfileRepository;
import org.aibles.intellihireresume.repository.ResumeSkillRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class SkillProfileServiceImplTest {

    private static final String USER = "u1";
    private static final String RESUME = "r1";
    private static final Clock CLOCK =
            Clock.fixed(LocalDate.of(2026, 11, 15).atStartOfDay(ZoneOffset.UTC).toInstant(), ZoneId.of("UTC"));

    @Mock ResumeRepository resumeRepository;
    @Mock ResumeSkillProfileRepository profileRepository;
    @Mock ResumeExperienceRepository experienceRepository;
    @Mock ResumeEducationRepository educationRepository;
    @Mock ResumeSkillRepository resumeSkillRepository;
    @Mock SkillProfileMapper profileMapper;
    SkillProfileServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new SkillProfileServiceImpl(resumeRepository, profileRepository, experienceRepository,
                educationRepository, resumeSkillRepository, profileMapper, CLOCK);
    }

    private void owned() {
        when(resumeRepository.findByIdAndUserIdAndActiveTrue(RESUME, USER)).thenReturn(Optional.of(new Resume()));
    }

    private void resumeData() {
        Skill unity = Skill.builder().name("Unity").type(SkillType.TECHNICAL).category("Game").build();
        unity.setId("s1");
        when(experienceRepository.findByResumeIdOrderByStartDateDesc(RESUME)).thenReturn(List.of(
                ResumeExperience.builder().startDate(LocalDate.of(2023, 11, 15)).current(true).build()));
        when(resumeSkillRepository.findByResumeIdOrderByPrimaryDescCreatedAtAsc(RESUME)).thenReturn(List.of(
                ResumeSkill.builder().skill(unity).confidenceScore(new BigDecimal("0.9")).primary(true).build()));
        when(educationRepository.findByResumeIdOrderByStartYearDesc(RESUME)).thenReturn(List.of());
        when(profileRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void rebuild_createsProfileWithYearsSeniorityTopSkillsAndSummary() {
        resumeData();
        when(profileRepository.findByResumeId(RESUME)).thenReturn(Optional.empty());

        service.rebuild(RESUME, " Unity developer ", CodeLevel.INTERMEDIATE, " Uses events ");

        ArgumentCaptor<ResumeSkillProfile> saved = ArgumentCaptor.forClass(ResumeSkillProfile.class);
        verify(profileRepository).save(saved.capture());
        ResumeSkillProfile p = saved.getValue();
        assertThat(p.getResumeId()).isEqualTo(RESUME);
        assertThat(p.getYearsEstimated()).isEqualByComparingTo("3.0");
        assertThat(p.getSeniority()).isEqualTo(SeniorityLevel.MID);
        assertThat(p.getTopSkills()).singleElement().satisfies(t -> assertThat(t.name()).isEqualTo("Unity"));
        assertThat(p.getSummary()).isEqualTo("Unity developer");
        assertThat(p.getSignals().currentlyWorking()).isTrue();
        assertThat(p.getCodeLevel()).isEqualTo(CodeLevel.INTERMEDIATE);
        assertThat(p.getCodeLevelReason()).isEqualTo("Uses events");
        assertThat(p.getPracticeMonths()).isZero();
    }

    @Test
    void generate_keepsExistingSummaryAndResetsSeniority() {
        owned();
        resumeData();
        ResumeSkillProfile existing = ResumeSkillProfile.builder().resumeId(RESUME)
                .summary("Kept").seniority(SeniorityLevel.LEAD).codeLevel(CodeLevel.ADVANCED).build();
        when(profileRepository.findByResumeId(RESUME)).thenReturn(Optional.of(existing));

        service.generate(USER, RESUME);

        assertThat(existing.getSummary()).isEqualTo("Kept");
        assertThat(existing.getCodeLevel()).as("generate has no AI call: keeps the code level").isEqualTo(CodeLevel.ADVANCED);
        assertThat(existing.getSeniority()).isEqualTo(SeniorityLevel.MID);
    }

    @Test
    void otherUsersResume_isNotFound() {
        when(resumeRepository.findByIdAndUserIdAndActiveTrue(RESUME, USER)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.get(USER, RESUME)).extracting("errorCode").isEqualTo(ErrorCode.RES_001);
        assertThatThrownBy(() -> service.generate(USER, RESUME)).extracting("errorCode").isEqualTo(ErrorCode.RES_001);
        verifyNoInteractions(profileRepository);
    }

    @Test
    void get_noProfileYet_isPrf001() {
        owned();
        when(profileRepository.findByResumeId(RESUME)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.get(USER, RESUME)).extracting("errorCode").isEqualTo(ErrorCode.PRF_001);
    }

    @Test
    void update_changesOnlyGivenFields() {
        owned();
        ResumeSkillProfile existing = ResumeSkillProfile.builder().resumeId(RESUME)
                .summary("Old").seniority(SeniorityLevel.JUNIOR).build();
        when(profileRepository.findByResumeId(RESUME)).thenReturn(Optional.of(existing));
        when(profileRepository.save(existing)).thenReturn(existing);
        UpdateSkillProfileRequest request = new UpdateSkillProfileRequest();
        request.setSeniority(SeniorityLevel.MID);

        service.update(USER, RESUME, request);

        assertThat(existing.getSeniority()).isEqualTo(SeniorityLevel.MID);
        assertThat(existing.getSummary()).isEqualTo("Old");
    }
}
