package org.aibles.intellihirequestion.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import org.aibles.intellihirequestion.dto.request.DifficultyRequest;
import org.aibles.intellihirequestion.exception.BaseException;
import org.aibles.intellihirequestion.exception.ErrorCode;
import org.aibles.intellihirequestion.mapper.CatalogMapper;
import org.aibles.intellihirequestion.repository.QuestionRepository;
import org.aibles.intellihirequestion.repository.StudyArticleRepository;
import org.aibles.intellihirequestion.repository.DifficultyLevelRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DifficultyServiceImplTest {

    @Mock DifficultyLevelRepository difficultyRepository;
    @Mock QuestionRepository questionRepository;
    @Mock StudyArticleRepository articleRepository;
    DifficultyServiceImpl difficultyService;

    @BeforeEach
    void setUp() {
        difficultyService = new DifficultyServiceImpl(difficultyRepository, questionRepository, articleRepository, Mappers.getMapper(CatalogMapper.class));
    }

    private static DifficultyRequest request(String name) {
        DifficultyRequest request = new DifficultyRequest();
        request.setName(name);
        request.setWeight(4);
        return request;
    }

    @Test
    void create_normalisesNameToUpperCase() {
        when(difficultyRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        assertThat(difficultyService.create(request(" expert ")).getName()).isEqualTo("EXPERT");
    }

    @Test
    void create_duplicateName_throwsQue009() {
        when(difficultyRepository.existsByNameIgnoreCase("EASY")).thenReturn(true);

        assertThatThrownBy(() -> difficultyService.create(request("easy")))
                .isInstanceOf(BaseException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.QUE_009);
        verify(difficultyRepository, never()).save(any());
    }

    @Test
    void delete_usedByStudyArticle_throwsQue010() {
        when(difficultyRepository.findById("d")).thenReturn(Optional.of(
                org.aibles.intellihirequestion.entity.DifficultyLevel.builder().name("EASY").weight(1).build()));
        when(articleRepository.existsByDifficultyId("d")).thenReturn(true);

        assertThatThrownBy(() -> difficultyService.delete("d"))
                .extracting("errorCode").isEqualTo(ErrorCode.QUE_010);
        verify(difficultyRepository, never()).delete(any());
    }

    @Test
    void get_unknown_throwsQue003() {
        when(difficultyRepository.findById("x")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> difficultyService.get("x"))
                .isInstanceOf(BaseException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.QUE_003);
    }
}
