package org.aibles.intellihirequestion.service.impl;

import lombok.RequiredArgsConstructor;
import org.aibles.intellihirequestion.dto.request.RubricRequest;
import org.aibles.intellihirequestion.dto.response.RubricResponse;
import org.aibles.intellihirequestion.entity.Rubric;
import org.aibles.intellihirequestion.exception.BaseException;
import org.aibles.intellihirequestion.exception.ErrorCode;
import org.aibles.intellihirequestion.mapper.QuestionMapper;
import org.aibles.intellihirequestion.repository.RubricRepository;
import org.aibles.intellihirequestion.service.RubricService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class RubricServiceImpl implements RubricService {

    private final RubricRepository rubricRepository;
    private final QuestionSupport support;
    private final QuestionMapper questionMapper;

    @Override
    @Transactional
    public RubricResponse create(String questionId, RubricRequest request) {
        support.findActive(questionId);
        Rubric rubric = rubricRepository.findByQuestionId(questionId)
                .orElseGet(() -> Rubric.builder().questionId(questionId).build());
        if (rubric.getId() != null && rubric.isActive()) {
            throw new BaseException(ErrorCode.QUE_007);
        }
        rubric.setActive(true);
        questionMapper.apply(request, rubric);
        return questionMapper.toResponse(rubricRepository.save(rubric));
    }

    @Override
    @Transactional(readOnly = true)
    public RubricResponse get(String questionId) {
        support.findActive(questionId);
        return questionMapper.toResponse(findActive(questionId));
    }

    @Override
    @Transactional
    public RubricResponse update(String questionId, RubricRequest request) {
        support.findActive(questionId);
        Rubric rubric = findActive(questionId);
        questionMapper.apply(request, rubric);
        return questionMapper.toResponse(rubricRepository.save(rubric));
    }

    private Rubric findActive(String questionId) {
        return rubricRepository.findByQuestionIdAndActiveTrue(questionId)
                .orElseThrow(() -> new BaseException(ErrorCode.QUE_006));
    }
}
