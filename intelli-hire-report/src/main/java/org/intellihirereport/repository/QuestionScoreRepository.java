package org.intellihirereport.repository;

import org.intellihirereport.entity.QuestionScore;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface QuestionScoreRepository extends JpaRepository<QuestionScore, String> {

    List<QuestionScore> findByReportId(String reportId);
}
