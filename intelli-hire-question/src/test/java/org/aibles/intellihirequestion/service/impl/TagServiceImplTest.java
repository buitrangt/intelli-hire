package org.aibles.intellihirequestion.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.util.Optional;
import org.aibles.intellihirequestion.dto.request.TagRequest;
import org.aibles.intellihirequestion.entity.Tag;
import org.aibles.intellihirequestion.exception.BaseException;
import org.aibles.intellihirequestion.exception.ErrorCode;
import org.aibles.intellihirequestion.mapper.CatalogMapper;
import org.aibles.intellihirequestion.repository.TagRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class TagServiceImplTest {

    @Mock TagRepository tagRepository;
    TagServiceImpl tagService;

    @BeforeEach
    void setUp() {
        tagService = new TagServiceImpl(tagRepository, Mappers.getMapper(CatalogMapper.class));
    }

    private static TagRequest request(String name) {
        TagRequest request = new TagRequest();
        request.setName(name);
        return request;
    }

    @Test
    void create_trimsName() {
        when(tagRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        assertThat(tagService.create(request("  sql ")).getName()).isEqualTo("sql");
    }

    @Test
    void update_nameTakenByAnotherTag_throwsQue009() {
        when(tagRepository.findById("t1")).thenReturn(Optional.of(Tag.builder().name("old").build()));
        when(tagRepository.existsByNameIgnoreCaseAndIdNot("SQL", "t1")).thenReturn(true);

        assertThatThrownBy(() -> tagService.update("t1", request("SQL")))
                .isInstanceOf(BaseException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.QUE_009);
    }

    @Test
    void delete_unknown_throwsQue004() {
        when(tagRepository.findById("x")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> tagService.delete("x"))
                .isInstanceOf(BaseException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.QUE_004);
    }
}
