package org.intellihirequestion.service.impl;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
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
        List<Topic> topics = topicRepository.findByActiveTrueOrderByOrderAscNameAsc();
        Map<String, TopicTreeNode> nodes = new LinkedHashMap<>();
        for (Topic topic : topics) {
            nodes.put(topic.getId(), TopicTreeNode.builder()
                    .id(topic.getId())
                    .name(topic.getName())
                    .description(topic.getDescription())
                    .order(topic.getOrder())
                    .build());
        }
        List<TopicTreeNode> roots = new ArrayList<>();
        for (Topic topic : topics) {
            TopicTreeNode parent = topic.getParentId() == null ? null : nodes.get(topic.getParentId());
            (parent == null ? roots : parent.getChildren()).add(nodes.get(topic.getId()));
        }
        return roots;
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
        String parentId = blankToNull(request.getParentId());
        if (parentId != null) {
            findActive(parentId);
        }
        Topic topic = Topic.builder()
                .name(request.getName().strip())
                .description(request.getDescription())
                .parentId(parentId)
                .order(request.getOrder() == null ? 0 : request.getOrder())
                .build();
        return mapper.toResponse(topicRepository.save(topic));
    }

    @Override
    @Transactional
    @CacheEvict(cacheNames = CacheNames.TOPICS, allEntries = true)
    public TopicResponse update(String id, TopicRequest request) {
        Topic topic = findActive(id);
        String parentId = blankToNull(request.getParentId());
        if (parentId != null) {
            findActive(parentId);
            ensureNoCycle(id, parentId);
        }
        topic.setName(request.getName().strip());
        topic.setDescription(request.getDescription());
        topic.setParentId(parentId);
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

    /** Walks up from the new parent; reaching the topic itself means the move would create a cycle. */
    private void ensureNoCycle(String topicId, String newParentId) {
        Set<String> seen = new HashSet<>();
        String current = newParentId;
        while (current != null && seen.add(current)) {
            if (current.equals(topicId)) {
                throw new BaseException(ErrorCode.QUE_011);
            }
            current = topicRepository.findById(current).map(Topic::getParentId).orElse(null);
        }
    }

    private Topic findActive(String id) {
        return topicRepository.findByIdAndActiveTrue(id).orElseThrow(() -> new BaseException(ErrorCode.QUE_002));
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }
}
