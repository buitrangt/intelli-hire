package org.aibles.intellihirequestion.service.impl;

import lombok.RequiredArgsConstructor;
import org.aibles.intellihirequestion.dto.request.ModerationStatusRequest;
import org.aibles.intellihirequestion.dto.request.ResubmitQuestionRequest;
import org.aibles.intellihirequestion.dto.response.PageResponse;
import org.aibles.intellihirequestion.dto.response.QuestionResponse;
import org.aibles.intellihirequestion.entity.Question;
import org.aibles.intellihirequestion.entity.enums.QuestionStatus;
import org.aibles.intellihirequestion.exception.BaseException;
import org.aibles.intellihirequestion.exception.ErrorCode;
import org.aibles.intellihirequestion.repository.QuestionRepository;
import org.aibles.intellihirequestion.service.QuestionModerationService;
import org.aibles.intellihirequestion.specification.QuestionFilter;
import org.aibles.intellihirequestion.specification.QuestionSpecifications;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class QuestionModerationServiceImpl implements QuestionModerationService {

    private final QuestionRepository questionRepository;
    private final QuestionSupport support;
    private final RandomQuestionPool randomPool;

    @Override
    @Transactional(readOnly = true)
    public PageResponse<QuestionResponse> listSubmitted(String userId, Pageable pageable) {
        QuestionFilter filter = QuestionFilter.builder().submittedById(userId).active(true).build();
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
        support.validateReferences(changes.getTopicId(), changes.getDifficultyId(), changes.getTagIds());
        if (changes.getTopicId() != null) {
            question.setTopicId(changes.getTopicId());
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
