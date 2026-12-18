package org.intellihirequestion.service.impl;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.intellihirequestion.config.CacheNames;
import org.intellihirequestion.dto.request.TopicRequest;
import org.intellihirequestion.dto.response.TopicResponse;
import org.intellihirequestion.dto.response.TopicTreeNode;
import org.intellihirequestion.entity.Topic;
import org.intellihirequestion.exception.BaseException;
import org.intellihirequestion.exception.ErrorCode;
import org.intellihirequestion.mapper.CatalogMapper;
import org.intellihirequestion.repository.QuestionRepository;
import org.intellihirequestion.repository.StudyArticleRepository;
import org.intellihirequestion.repository.TopicRepository;
import org.intellihirequestion.service.TopicService;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class TopicServiceImpl implements TopicService {

    private final TopicRepository topicRepository;
    private final QuestionRepository questionRepository;
    private final StudyArticleRepository articleRepository;
    private final CatalogMapper mapper;

    @Override
    @Transactional(readOnly = true)
    @Cacheable(cacheNames = CacheNames.TOPICS, key = "'all'")
    public List<TopicResponse> list() {
        return mapper.toTopicResponses(topicRepository.findByActiveTrueOrderByOrderAscNameAsc());
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(cacheNames = CacheNames.TOPICS, key = "'tree'")
    public List<TopicTreeNode> tree() {
        // Topics are flat (no parent/child): every topic is a root with no children. Kept for older clients.
        return topicRepository.findByActiveTrueOrderByOrderAscNameAsc().stream()
                .map(topic -> TopicTreeNode.builder()
                        .id(topic.getId())
                        .name(topic.getName())
                        .description(topic.getDescription())
                        .order(topic.getOrder())
                        .build())
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public TopicResponse get(String id) {
        return mapper.toResponse(findActive(id));
    }

    @Override
    @Transactional
    @CacheEvict(cacheNames = CacheNames.TOPICS, allEntries = true)
    public String resolveIdByName(String name) {
        String clean = name.strip().replaceAll("\\s+", " ");
        return topicRepository.findFirstByNameIgnoreCaseAndActiveTrue(clean)
                .map(Topic::getId)
                .orElseGet(() -> topicRepository.save(Topic.builder().name(clean).build()).getId());
    }

    @Override
    @Transactional
    @CacheEvict(cacheNames = CacheNames.TOPICS, allEntries = true)
    public TopicResponse create(TopicRequest request) {
        Topic topic = Topic.builder()
                .name(request.getName().strip())
                .description(request.getDescription())
                .order(request.getOrder() == null ? 0 : request.getOrder())
                .build();
        return mapper.toResponse(topicRepository.save(topic));
    }

    @Override
    @Transactional
    @CacheEvict(cacheNames = CacheNames.TOPICS, allEntries = true)
    public TopicResponse update(String id, TopicRequest request) {
        Topic topic = findActive(id);
        topic.setName(request.getName().strip());
        topic.setDescription(request.getDescription());
        if (request.getOrder() != null) {
            topic.setOrder(request.getOrder());
        }
        return mapper.toResponse(topicRepository.save(topic));
    }

    @Override
    @Transactional
    @CacheEvict(cacheNames = CacheNames.TOPICS, allEntries = true)
    public void delete(String id) {
        Topic topic = findActive(id);
        if (questionRepository.existsByTopicIdAndActiveTrue(id) || articleRepository.existsByTopicIdAndActiveTrue(id)) {
            throw new BaseException(ErrorCode.QUE_010);
        }
        topic.setActive(false);
        topicRepository.save(topic);
    }

    private Topic findActive(String id) {
        return topicRepository.findByIdAndActiveTrue(id).orElseThrow(() -> new BaseException(ErrorCode.QUE_002));
    }
}
