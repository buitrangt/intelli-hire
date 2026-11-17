package org.aibles.intellihirequestion.service.impl;

import lombok.RequiredArgsConstructor;
import org.aibles.intellihirequestion.dto.request.StudyArticleRequest;
import org.aibles.intellihirequestion.dto.response.PageResponse;
import org.aibles.intellihirequestion.dto.response.StudyArticleResponse;
import org.aibles.intellihirequestion.entity.StudyArticle;
import org.aibles.intellihirequestion.exception.BaseException;
import org.aibles.intellihirequestion.exception.ErrorCode;
import org.aibles.intellihirequestion.mapper.StudyArticleMapper;
import org.aibles.intellihirequestion.repository.StudyArticleRepository;
import org.aibles.intellihirequestion.service.StudyArticleService;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class StudyArticleServiceImpl implements StudyArticleService {

    private final StudyArticleRepository articleRepository;
    private final QuestionSupport support;
    private final StudyArticleMapper mapper;

    @Override
    @Transactional(readOnly = true)
    public PageResponse<StudyArticleResponse> list(String topicId, String difficultyId, Pageable pageable) {
        String topic = blankToNull(topicId);
        String difficulty = blankToNull(difficultyId);
        Specification<StudyArticle> spec = (root, query, cb) -> cb.and(
                cb.isTrue(root.get("active")),
                topic == null ? cb.conjunction() : cb.equal(root.get("topicId"), topic),
                difficulty == null ? cb.conjunction() : cb.equal(root.get("difficultyId"), difficulty));
        return PageResponse.from(articleRepository.findAll(spec, pageable), mapper::toResponses);
    }

    @Override
    @Transactional(readOnly = true)
    public StudyArticleResponse get(String id) {
        return mapper.toResponse(findActive(id));
    }

    @Override
    @Transactional
    public StudyArticleResponse create(StudyArticleRequest request) {
        StudyArticle article = StudyArticle.builder().build();
        apply(request, article);
        return mapper.toResponse(articleRepository.save(article));
    }

    @Override
    @Transactional
    public StudyArticleResponse update(String id, StudyArticleRequest request) {
        StudyArticle article = findActive(id);
        apply(request, article);
        return mapper.toResponse(articleRepository.save(article));
    }

    @Override
    @Transactional
    public void delete(String id) {
        StudyArticle article = findActive(id);
        article.setActive(false);
        articleRepository.save(article);
    }

    private void apply(StudyArticleRequest request, StudyArticle article) {
        String difficultyId = blankToNull(request.getDifficultyId());
        support.validateReferences(request.getTopicId(), difficultyId, null);
        article.setTopicId(request.getTopicId());
        article.setDifficultyId(difficultyId);
        article.setTitle(request.getTitle().strip());
        article.setUrl(request.getUrl().strip());
        article.setSource(blankToNull(request.getSource()));
    }

    private StudyArticle findActive(String id) {
        return articleRepository.findByIdAndActiveTrue(id).orElseThrow(() -> new BaseException(ErrorCode.QUE_008));
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }
}
