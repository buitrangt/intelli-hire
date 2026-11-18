package org.aibles.intellihirereport.service.impl;

import org.aibles.intellihirereport.dto.UserProgressResponse;
import org.aibles.intellihirereport.entity.UserProgress;
import org.aibles.intellihirereport.exception.NotFoundException;
import org.aibles.intellihirereport.mapper.ReportMapper;
import org.aibles.intellihirereport.repository.UserProgressRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserProgressServiceImplTest {

    @Mock
    private UserProgressRepository userProgressRepository;

    @Mock
    private ReportMapper reportMapper;

    @InjectMocks
    private UserProgressServiceImpl userProgressService;

    private UserProgress progressEntity;
    private UserProgressResponse progressResponse;

    @BeforeEach
    void setUp() {
        progressEntity = UserProgress.builder()
                .userId(1L)
                .skillName("Java")
                .latestScore(8.0)
                .averageScore(8.0)
                .totalAttempts(1)
                .scoreTrend(new ArrayList<>(List.of(8.0)))
                .build();
        progressEntity.setId("prg-001");

        progressResponse = UserProgressResponse.builder()
                .id("prg-001")
                .userId(1L)
                .skillName("Java")
                .latestScore(8.0)
                .averageScore(8.0)
                .totalAttempts(1)
                .scoreTrend(List.of(8.0))
                .build();
    }

    @Test
    @DisplayName("getByUserId - returns progress list")
    void getByUserId_success() {
        when(userProgressRepository.findByUserIdOrderBySkillNameAsc(1L)).thenReturn(List.of(progressEntity));
        when(reportMapper.toUserProgressResponse(progressEntity)).thenReturn(progressResponse);

        List<UserProgressResponse> result = userProgressService.getByUserId(1L);

        assertEquals(1, result.size());
        assertEquals("Java", result.get(0).getSkillName());
    }

    @Test
    @DisplayName("getByUserIdAndSkillName - success")
    void getByUserIdAndSkillName_success() {
        when(userProgressRepository.findByUserIdAndSkillName(1L, "Java")).thenReturn(Optional.of(progressEntity));
        when(reportMapper.toUserProgressResponse(progressEntity)).thenReturn(progressResponse);

        UserProgressResponse result = userProgressService.getByUserIdAndSkillName(1L, "Java");

        assertNotNull(result);
        assertEquals("Java", result.getSkillName());
    }

    @Test
    @DisplayName("getByUserIdAndSkillName - not found throws NotFoundException")
    void getByUserIdAndSkillName_notFound_shouldThrowException() {
        when(userProgressRepository.findByUserIdAndSkillName(1L, "Unknown")).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> userProgressService.getByUserIdAndSkillName(1L, "Unknown"));
    }

    @Test
    @DisplayName("updateProgress - create new progress if not exists")
    void updateProgress_newSkill() {
        when(userProgressRepository.findByUserIdAndSkillNameForUpdate(1L, "Python")).thenReturn(Optional.empty());

        userProgressService.updateProgress(1L, "Python", 9.0);

        ArgumentCaptor<UserProgress> captor = ArgumentCaptor.forClass(UserProgress.class);
        verify(userProgressRepository).save(captor.capture());

        UserProgress saved = captor.getValue();
        assertEquals(1L, saved.getUserId());
        assertEquals("Python", saved.getSkillName());
        assertEquals(9.0, saved.getLatestScore());
        assertEquals(9.0, saved.getAverageScore());
        assertEquals(1, saved.getTotalAttempts());
        assertEquals(List.of(9.0), saved.getScoreTrend());
    }

    @Test
    @DisplayName("updateProgress - update existing skill and calculate running average")
    void updateProgress_existingSkill() {
        when(userProgressRepository.findByUserIdAndSkillNameForUpdate(1L, "Java")).thenReturn(Optional.of(progressEntity));

        userProgressService.updateProgress(1L, "Java", 10.0);

        ArgumentCaptor<UserProgress> captor = ArgumentCaptor.forClass(UserProgress.class);
        verify(userProgressRepository).save(captor.capture());

        UserProgress updated = captor.getValue();
        assertEquals(2, updated.getTotalAttempts());
        assertEquals(10.0, updated.getLatestScore());
        assertEquals(9.0, updated.getAverageScore()); // (8.0 * 1 + 10.0) / 2 = 9.0
        assertEquals(List.of(8.0, 10.0), updated.getScoreTrend());
    }

    @Test
    @DisplayName("updateProgress - trend capped at 50 elements")
    void updateProgress_trendCappedAt50() {
        List<Double> longTrend = new ArrayList<>(Collections.nCopies(50, 7.0));
        progressEntity.setScoreTrend(longTrend);
        progressEntity.setTotalAttempts(50);
        progressEntity.setAverageScore(7.0);

        when(userProgressRepository.findByUserIdAndSkillNameForUpdate(1L, "Java")).thenReturn(Optional.of(progressEntity));

        userProgressService.updateProgress(1L, "Java", 10.0);

        ArgumentCaptor<UserProgress> captor = ArgumentCaptor.forClass(UserProgress.class);
        verify(userProgressRepository).save(captor.capture());

        UserProgress updated = captor.getValue();
        assertEquals(50, updated.getScoreTrend().size());
        assertEquals(10.0, updated.getScoreTrend().get(49));
    }
}
