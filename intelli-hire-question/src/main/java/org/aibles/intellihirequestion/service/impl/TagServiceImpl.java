package org.aibles.intellihirequestion.service.impl;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.aibles.intellihirequestion.config.CacheNames;
import org.aibles.intellihirequestion.dto.request.TagRequest;
import org.aibles.intellihirequestion.dto.response.TagResponse;
import org.aibles.intellihirequestion.entity.Tag;
import org.aibles.intellihirequestion.exception.BaseException;
import org.aibles.intellihirequestion.exception.ErrorCode;
import org.aibles.intellihirequestion.mapper.CatalogMapper;
import org.aibles.intellihirequestion.repository.TagRepository;
import org.aibles.intellihirequestion.service.TagService;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class TagServiceImpl implements TagService {

    private final TagRepository tagRepository;
    private final CatalogMapper mapper;

    @Override
    @Transactional(readOnly = true)
    @Cacheable(cacheNames = CacheNames.TAGS, key = "'all'")
    public List<TagResponse> list() {
        return mapper.toTagResponses(tagRepository.findAllByOrderByNameAsc());
    }

    @Override
    @Transactional
    @CacheEvict(cacheNames = CacheNames.TAGS, allEntries = true)
    public TagResponse create(TagRequest request) {
        String name = request.getName().strip();
        if (tagRepository.existsByNameIgnoreCase(name)) {
            throw new BaseException(ErrorCode.QUE_009);
        }
        return mapper.toResponse(tagRepository.save(Tag.builder().name(name).build()));
    }

    @Override
    @Transactional
    @CacheEvict(cacheNames = CacheNames.TAGS, allEntries = true)
    public TagResponse update(String id, TagRequest request) {
        Tag tag = tagRepository.findById(id).orElseThrow(() -> new BaseException(ErrorCode.QUE_004));
        String name = request.getName().strip();
        if (tagRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new BaseException(ErrorCode.QUE_009);
        }
        tag.setName(name);
        return mapper.toResponse(tagRepository.save(tag));
    }

    @Override
    @Transactional
    @CacheEvict(cacheNames = CacheNames.TAGS, allEntries = true)
    public void delete(String id) {
        Tag tag = tagRepository.findById(id).orElseThrow(() -> new BaseException(ErrorCode.QUE_004));
        tagRepository.delete(tag);
    }
}
