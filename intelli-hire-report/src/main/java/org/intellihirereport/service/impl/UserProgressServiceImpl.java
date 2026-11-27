package org.intellihirereport.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.intellihirereport.dto.UserProgressResponse;
import org.intellihirereport.entity.SkillScore;
import org.intellihirereport.entity.UserProgress;
import org.intellihirereport.exception.ErrorCode;
import org.intellihirereport.exception.NotFoundException;
import org.intellihirereport.mapper.ReportMapper;
import org.intellihirereport.repository.SkillScoreRepository;
import org.intellihirereport.repository.UserProgressRepository;
import org.intellihirereport.service.UserProgressService;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserProgressServiceImpl implements UserProgressService {

    private static final int TREND_LIMIT = 50;

    private final UserProgressRepository userProgressRepository;
    private final ReportMapper reportMapper;
    private final SkillScoreRepository skillScoreRepository;

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "user_progress", key = "#userId")
    public List<UserProgressResponse> getByUserId(Long userId) {
        log.debug("Getting progress for userId: {}", userId);

        List<UserProgress> progressList = userProgressRepository
                .findByUserIdOrderBySkillNameAsc(userId);

        return progressList.stream()
                .map(reportMapper::toUserProgressResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "user_progress_skill", key = "#userId + ':' + #skillName")
    public UserProgressResponse getByUserIdAndSkillName(Long userId, String skillName) {
        log.debug("Getting progress for userId: {}, skill: {}", userId, skillName);

        UserProgress progress = userProgressRepository
                .findByUserIdAndSkillName(userId, skillName)
                .orElseThrow(() -> new NotFoundException(ErrorCode.PRG_001));

        return reportMapper.toUserProgressResponse(progress);
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "user_progress", key = "#userId"),
            @CacheEvict(value = "user_progress_skill", key = "#userId + ':' + #skillName")
    })
    public void updateProgress(Long userId, String skillName, Double score) {
        log.debug("Updating progress for userId: {}, skill: {}, score: {}", userId, skillName, score);

        Optional<UserProgress> existing = userProgressRepository
                .findByUserIdAndSkillNameForUpdate(userId, skillName);

        if (existing.isPresent()) {
            UserProgress progress = existing.get();
            int newAttempts = progress.getTotalAttempts() + 1;
            double newAverage = ((progress.getAverageScore() * progress.getTotalAttempts()) + score) / newAttempts;

            progress.setLatestScore(score);
            progress.setAverageScore(newAverage);
            progress.setTotalAttempts(newAttempts);

            // Update score trend (append new score, cap at 50 entries)
            List<Double> trend = progress.getScoreTrend() != null
                    ? new ArrayList<>(progress.getScoreTrend())
                    : new ArrayList<>();
            trend.add(score);
            if (trend.size() > TREND_LIMIT) {
                trend = new ArrayList<>(trend.subList(trend.size() - TREND_LIMIT, trend.size()));
            }
            progress.setScoreTrend(trend);

            userProgressRepository.save(progress);
            log.debug("Updated existing progress for skill: {}", skillName);
        } else {
            List<Double> trend = new ArrayList<>();
            trend.add(score);

            UserProgress newProgress = UserProgress.builder()
                    .userId(userId)
                    .skillName(skillName)
                    .latestScore(score)
                    .averageScore(score)
                    .totalAttempts(1)
                    .scoreTrend(trend)
                    .build();

            userProgressRepository.save(newProgress);
            log.debug("Created new progress for skill: {}", skillName);
        }
    }

    @Override
    @Transactional
    public void rebuildProgressExcludingReport(Long userId, String skillName, String reportId) {
        // Use the same row lock as report creation before reading the remaining attempts.
        Optional<UserProgress> existing = userProgressRepository.findByUserIdAndSkillNameForUpdate(userId, skillName);
        List<Double> scores = skillScoreRepository.findRemainingAttempts(userId, skillName, reportId).stream()
                .map(SkillScore::averagePerQuestion)
                .toList();
        if (scores.isEmpty()) {
            existing.ifPresent(userProgressRepository::delete);
            return;
        }

        UserProgress progress = existing.orElseGet(() -> UserProgress.builder()
                .userId(userId).skillName(skillName).build());
        progress.setTotalAttempts(scores.size());
        progress.setLatestScore(scores.getLast());
        progress.setAverageScore(scores.stream().mapToDouble(Double::doubleValue).average().orElseThrow());
        progress.setScoreTrend(new ArrayList<>(scores.subList(Math.max(0, scores.size() - TREND_LIMIT), scores.size())));
        userProgressRepository.save(progress);
    }

}
