package org.aibles.intellihireresume.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.Optional;
import org.aibles.intellihireresume.exception.BaseException;
import org.aibles.intellihireresume.exception.ErrorCode;
import org.aibles.intellihireresume.mapper.SkillMapper;
import org.aibles.intellihireresume.repository.SkillRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class SkillServiceImplTest {

    @Mock SkillRepository skillRepository;
    @Mock SkillMapper skillMapper;
    @InjectMocks SkillServiceImpl skillService;

    @Test
    void list_noCategory_returnsAllActive() {
        skillService.list(null);

        verify(skillRepository).findByActiveTrueOrderByNameAsc();
        verify(skillRepository, never()).findByCategoryIgnoreCaseAndActiveTrueOrderByNameAsc(any());
    }

    @Test
    void list_withCategory_filtersByTrimmedCategory() {
        skillService.list("  Backend ");

        verify(skillRepository).findByCategoryIgnoreCaseAndActiveTrueOrderByNameAsc("Backend");
    }

    @Test
    void get_unknownOrInactive_throwsSkl001() {
        when(skillRepository.findByIdAndActiveTrue("x")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> skillService.get("x"))
                .isInstanceOf(BaseException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.SKL_001);
    }

    @Test
    void search_blankKeyword_returnsEmptyWithoutQuery() {
        assertThat(skillService.search("   ")).isEqualTo(List.of());

        verifyNoInteractions(skillRepository);
    }
}
