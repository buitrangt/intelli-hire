package org.intellihirequestion.service.impl;

import lombok.RequiredArgsConstructor;
import org.intellihirequestion.dto.request.ModerationStatusRequest;
import org.intellihirequestion.dto.request.ResubmitQuestionRequest;
import org.intellihirequestion.dto.response.PageResponse;
import org.intellihirequestion.dto.response.QuestionResponse;
import org.intellihirequestion.entity.Question;
import org.intellihirequestion.entity.enums.QuestionStatus;
import org.intellihirequestion.exception.BaseException;
import org.intellihirequestion.exception.ErrorCode;
import org.intellihirequestion.repository.QuestionRepository;
import org.intellihirequestion.service.QuestionModerationService;
import org.intellihirequestion.service.TopicService;
import org.intellihirequestion.specification.QuestionFilter;
import org.intellihirequestion.specification.QuestionSpecifications;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class QuestionModerationServiceImpl implements QuestionModerationService {

    private final QuestionRepository questionRepository;
    private final QuestionSupport support;
    private final RandomQuestionPool randomPool;
    private final TopicService topicService;

    @Override
    @Transactional(readOnly = true)
    public PageResponse<QuestionResponse> listSubmitted(String userId, QuestionStatus status, Pageable pageable) {
        QuestionFilter filter = QuestionFilter.builder().submittedById(userId).status(status).active(true).build();
        return PageResponse.from(questionRepository.findAll(QuestionSpecifications.matching(filter), pageable),
                support::toResponses);
    }

    @Override
    @Transactional
    public QuestionResponse resubmit(String id, String userId, ResubmitQuestionRequest changes) {
        Question question = support.findActive(id);
        if (userId == null || !userId.equals(question.getSubmittedById())) {
            throw new BaseException(ErrorCode.QUE_403);
        }
        if (question.getStatus() != QuestionStatus.REJECTED) {
            throw new BaseException(ErrorCode.QUE_409);
        }
        if (changes != null) {
            applyChanges(question, changes);
        }
        question.setStatus(QuestionStatus.PENDING);
        question.setRejectionReason(null);
        questionRepository.save(question);
        return support.toResponse(question);
    }

    @Override
    @Transactional
    public void withdraw(String id, String userId) {
        Question question = support.findActive(id);
        if (userId == null || !userId.equals(question.getSubmittedById())) {
            throw new BaseException(ErrorCode.QUE_403);
        }
        if (question.getStatus() != QuestionStatus.PENDING && question.getStatus() != QuestionStatus.REJECTED) {
            throw new BaseException(ErrorCode.QUE_012);
        }
        // Never APPROVED, so never in the random pool or an interview; rubric and tags go by ON DELETE CASCADE.
        questionRepository.delete(question);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<QuestionResponse> adminList(QuestionFilter filter, Pageable pageable) {
        return PageResponse.from(questionRepository.findAll(QuestionSpecifications.matching(filter), pageable),
                support::toResponses);
    }

    @Override
    @Transactional(readOnly = true)
    public QuestionResponse adminGet(String id) {
        return support.toResponse(findAny(id));
    }

    @Override
    @Transactional
    public QuestionResponse setStatus(String id, ModerationStatusRequest request) {
        Question question = findAny(id);
        question.setStatus(request.getStatus());
        boolean rejected = request.getStatus() == QuestionStatus.REJECTED;
        question.setRejectionReason(rejected ? blankToNull(request.getRejectionReason()) : null);
        questionRepository.save(question);
        randomPool.evictAll();
        return support.toResponse(question);
    }

    private void applyChanges(Question question, ResubmitQuestionRequest changes) {
        String topicId = changes.getTopicName() != null && !changes.getTopicName().isBlank()
                ? topicService.resolveIdByName(changes.getTopicName())
                : changes.getTopicId();
        support.validateReferences(topicId, changes.getDifficultyId(), changes.getTagIds());
        if (topicId != null) {
            question.setTopicId(topicId);
        }
        if (changes.getDifficultyId() != null) {
            question.setDifficultyId(changes.getDifficultyId());
        }
        if (changes.getQuestionText() != null && !changes.getQuestionText().isBlank()) {
            question.setQuestionText(changes.getQuestionText().strip());
        }
        if (changes.getQuestionType() != null) {
            question.setQuestionType(changes.getQuestionType());
        }
        if (changes.getTagIds() != null) {
            support.replaceTags(question.getId(), changes.getTagIds());
        }
    }

    private Question findAny(String id) {
        return questionRepository.findById(id).orElseThrow(() -> new BaseException(ErrorCode.QUE_001));
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }
}
