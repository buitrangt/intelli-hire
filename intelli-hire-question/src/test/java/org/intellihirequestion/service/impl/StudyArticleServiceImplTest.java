package org.aibles.intellihirequestion.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import org.aibles.intellihirequestion.dto.request.StudyArticleRequest;
import org.aibles.intellihirequestion.entity.StudyArticle;
import org.aibles.intellihirequestion.exception.BaseException;
import org.aibles.intellihirequestion.exception.ErrorCode;
import org.aibles.intellihirequestion.mapper.StudyArticleMapper;
import org.aibles.intellihirequestion.repository.StudyArticleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class StudyArticleServiceImplTest {

    @Mock StudyArticleRepository articleRepository;
    @Mock QuestionSupport support;
    StudyArticleServiceImpl articleService;

    @BeforeEach
    void setUp() {
        articleService = new StudyArticleServiceImpl(articleRepository, support, Mappers.getMapper(StudyArticleMapper.class));
    }

    private static StudyArticleRequest request() {
        StudyArticleRequest request = new StudyArticleRequest();
        request.setTopicId("t");
        request.setDifficultyId(" ");
        request.setTitle("  JVM internals ");
        request.setUrl("https://example.com/jvm");
        return request;
    }

    @Test
    void create_validatesTopicAndBlankDifficultyBecomesNull() {
        when(articleRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        var response = articleService.create(request());

        verify(support).validateReferences("t", null, null);
        assertThat(response.getTitle()).isEqualTo("JVM internals");
        assertThat(response.getDifficultyId()).isNull();
    }

    @Test
    void create_unknownTopic_isRejected() {
        doThrow(new BaseException(ErrorCode.QUE_002)).when(support).validateReferences("t", null, null);

        assertThatThrownBy(() -> articleService.create(request()))
                .extracting("errorCode").isEqualTo(ErrorCode.QUE_002);
        verify(articleRepository, never()).save(any());
    }

    @Test
    void delete_softDeletes_andUnknownThrowsQue008() {
        StudyArticle article = StudyArticle.builder().topicId("t").title("x").url("https://x").build();
        when(articleRepository.findByIdAndActiveTrue("a1")).thenReturn(Optional.of(article));
        when(articleRepository.findByIdAndActiveTrue("nope")).thenReturn(Optional.empty());

        articleService.delete("a1");

        assertThat(article.isActive()).isFalse();
        assertThatThrownBy(() -> articleService.delete("nope"))
                .extracting("errorCode").isEqualTo(ErrorCode.QUE_008);
    }
}
