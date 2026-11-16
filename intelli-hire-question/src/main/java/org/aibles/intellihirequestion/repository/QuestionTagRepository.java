package org.aibles.intellihirequestion.repository;

import java.util.Collection;
import java.util.List;
import org.aibles.intellihirequestion.entity.QuestionTag;
import org.aibles.intellihirequestion.entity.key.QuestionTagId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface QuestionTagRepository extends JpaRepository<QuestionTag, QuestionTagId> {

    List<QuestionTag> findByIdQuestionIdIn(Collection<String> questionIds);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from QuestionTag qt where qt.id.questionId = :questionId")
    void deleteByQuestionId(@Param("questionId") String questionId);
}
