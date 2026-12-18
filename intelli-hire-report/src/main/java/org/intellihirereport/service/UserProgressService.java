package org.intellihirereport.service;

import org.intellihirereport.dto.UserProgressResponse;

import java.util.List;

public interface UserProgressService {

    List<UserProgressResponse> getByUserId(Long userId);

    UserProgressResponse getByUserIdAndSkillName(Long userId, String skillName);

    void updateProgress(Long userId, String skillName, Double score);

    void rebuildProgressExcludingReport(Long userId, String skillName, String reportId);
}
