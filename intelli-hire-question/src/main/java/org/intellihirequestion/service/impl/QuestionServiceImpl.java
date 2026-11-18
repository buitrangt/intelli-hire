package org.aibles.intellihirequestion.service.impl;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.aibles.intellihirequestion.dto.request.QuestionRequest;
import org.aibles.intellihirequestion.dto.response.PageResponse;
import org.aibles.intellihirequestion.dto.response.QuestionResponse;
import org.aibles.intellihirequestion.entity.Question;
import org.aibles.intellihirequestion.entity.Rubric;
import org.aibles.intellihirequestion.entity.enums.QuestionStatus;
import org.aibles.intellihirequestion.exception.BaseException;
import org.aibles.intellihirequestion.exception.ErrorCode;
import org.aibles.intellihirequestion.mapper.QuestionMapper;
import org.aibles.intellihirequestion.repository.QuestionRepository;
import org.aibles.intellihirequestion.repository.RubricRepository;
import org.aibles.intellihirequestion.service.QuestionService;
import org.aibles.intellihirequestion.specification.QuestionFilter;
import org.aibles.intellihirequestion.specification.QuestionSpecifications;
import org.aibles.intellihirequestion.utils.SecurityUtils;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class QuestionServiceImpl implements QuestionService {

    private final QuestionRepository questionRepository;
    private final RubricRepository rubricRepository;
    private final QuestionSupport support;
    private final QuestionMapper questionMapper;
    private final RandomQuestionPool randomPool;

    @Override
    @Transactional
    public QuestionResponse create(QuestionRequest request, String userId, String userName) {
        support.validateReferences(request.getTopicId(), request.getDifficultyId(), request.getTagIds());
        Question question = questionRepository.save(Question.builder()
                .topicId(request.getTopicId())
                .difficultyId(request.getDifficultyId())
                .questionText(request.getQuestionText().strip())
                .questionType(request.getQuestionType())
                .status(QuestionStatus.PENDING)
                .submittedBy(userName)
                .submittedById(userId)
                .build());
        support.replaceTags(question.getId(), request.getTagIds());
        if (request.getRubric() != null) {
            Rubric rubric = Rubric.builder().questionId(question.getId()).build();
            questionMapper.apply(request.getRubric(), rubric);
            rubricRepository.save(rubric);
        }
        return support.toResponse(question);
    }

    @Override
    @Transactional
    public List<QuestionResponse> bulkCreate(List<QuestionRequest> requests, String userId, String userName) {
        return requests.stream().map(request -> create(request, userId, userName)).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public QuestionResponse get(String id, String userId, String role) {
        Question question = support.findActive(id);
        boolean visible = question.getStatus() == QuestionStatus.APPROVED
                || SecurityUtils.isAdmin(role)
                || (userId != null && userId.equals(question.getSubmittedById()));
        if (!visible) {
            throw new BaseException(ErrorCode.QUE_001);
        }
        return support.toResponse(question);
    }

    @Override
    @Transactional
    public QuestionResponse update(String id, QuestionRequest request) {
        Question question = support.findActive(id);
        support.validateReferences(request.getTopicId(), request.getDifficultyId(), request.getTagIds());
        question.setTopicId(request.getTopicId());
        question.setDifficultyId(request.getDifficultyId());
        question.setQuestionText(request.getQuestionText().strip());
        question.setQuestionType(request.getQuestionType());
        questionRepository.save(question);
        support.replaceTags(id, request.getTagIds());
        randomPool.evictAll();
        return support.toResponse(question);
    }

    @Override
    @Transactional
    public void delete(String id) {
        Question question = support.findActive(id);
        question.setActive(false);
        questionRepository.save(question);
        rubricRepository.findByQuestionId(id).ifPresent(rubric -> {
            rubric.setActive(false);
            rubricRepository.save(rubric);
        });
        randomPool.evictAll();
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<QuestionResponse> search(QuestionFilter filter, Pageable pageable, String role) {
        return PageResponse.from(
                questionRepository.findAll(QuestionSpecifications.matching(visibleTo(filter, role)), pageable),
                support::toResponses);
    }

    /** Admins keep their filter; everyone else is pinned to APPROVED, active questions. */
    static QuestionFilter visibleTo(QuestionFilter filter, String role) {
        return SecurityUtils.isAdmin(role)
                ? filter
                : filter.toBuilder().status(QuestionStatus.APPROVED).active(true).submittedById(null).build();
    }

    @Override
    @Transactional(readOnly = true)
    public long count(String topicId, String difficultyId) {
        QuestionFilter filter = QuestionFilter.builder()
                .topicId(topicId)
                .difficultyId(difficultyId)
                .status(QuestionStatus.APPROVED)
                .active(true)
                .build();
        return questionRepository.count(QuestionSpecifications.matching(filter));
    }
}
