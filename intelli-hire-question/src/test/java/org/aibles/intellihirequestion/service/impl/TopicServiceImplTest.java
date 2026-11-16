package org.aibles.intellihirequestion.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import org.aibles.intellihirequestion.dto.request.TopicRequest;
import org.aibles.intellihirequestion.dto.response.TopicTreeNode;
import org.aibles.intellihirequestion.entity.Topic;
import org.aibles.intellihirequestion.exception.BaseException;
import org.aibles.intellihirequestion.exception.ErrorCode;
import org.aibles.intellihirequestion.mapper.CatalogMapper;
import org.aibles.intellihirequestion.repository.QuestionRepository;
import org.aibles.intellihirequestion.repository.StudyArticleRepository;
import org.aibles.intellihirequestion.repository.TopicRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class TopicServiceImplTest {

    @Mock TopicRepository topicRepository;
    @Mock QuestionRepository questionRepository;
    @Mock StudyArticleRepository articleRepository;
    TopicServiceImpl topicService;

    @BeforeEach
    void setUp() {
        topicService = new TopicServiceImpl(topicRepository, questionRepository, articleRepository, Mappers.getMapper(CatalogMapper.class));
    }

    private static Topic topic(String id, String parentId) {
        Topic topic = Topic.builder().name(id.toUpperCase()).parentId(parentId).build();
        topic.setId(id);
        return topic;
    }

    private static TopicRequest request(String parentId) {
        TopicRequest request = new TopicRequest();
        request.setName(" Java ");
        request.setParentId(parentId);
        return request;
    }

    @Test
    void tree_nestsChildren_andOrphansOfInactiveParentBecomeRoots() {
        when(topicRepository.findByActiveTrueOrderByOrderAscNameAsc()).thenReturn(List.of(
                topic("root", null), topic("child", "root"), topic("grandchild", "child"), topic("orphan", "gone")));

        List<TopicTreeNode> tree = topicService.tree();

        assertThat(tree).extracting(TopicTreeNode::getId).containsExactly("root", "orphan");
        assertThat(tree.get(0).getChildren()).extracting(TopicTreeNode::getId).containsExactly("child");
        assertThat(tree.get(0).getChildren().get(0).getChildren()).extracting(TopicTreeNode::getId)
                .containsExactly("grandchild");
    }

    @Test
    void create_unknownParent_throwsQue002() {
        when(topicRepository.findByIdAndActiveTrue("p")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> topicService.create(request("p")))
                .isInstanceOf(BaseException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.QUE_002);
        verify(topicRepository, never()).save(any());
    }

    @Test
    void create_trimsNameAndDefaultsOrder() {
        when(topicRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        var response = topicService.create(request(" "));

        assertThat(response.getName()).isEqualTo("Java");
        assertThat(response.getParentId()).isNull();
        assertThat(response.getOrder()).isZero();
    }

    @Test
    void update_parentIsDescendant_throwsQue011() {
        // a <- b <- c ; moving a under c would loop
        when(topicRepository.findByIdAndActiveTrue("a")).thenReturn(Optional.of(topic("a", null)));
        when(topicRepository.findByIdAndActiveTrue("c")).thenReturn(Optional.of(topic("c", "b")));
        when(topicRepository.findById("c")).thenReturn(Optional.of(topic("c", "b")));
        when(topicRepository.findById("b")).thenReturn(Optional.of(topic("b", "a")));

        assertThatThrownBy(() -> topicService.update("a", request("c")))
                .isInstanceOf(BaseException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.QUE_011);
    }

    @Test
    void update_selfAsParent_throwsQue011() {
        when(topicRepository.findByIdAndActiveTrue("a")).thenReturn(Optional.of(topic("a", null)));

        assertThatThrownBy(() -> topicService.update("a", request("a")))
                .isInstanceOf(BaseException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.QUE_011);
    }

    @Test
    void delete_softDeletes() {
        Topic topic = topic("a", null);
        when(topicRepository.findByIdAndActiveTrue("a")).thenReturn(Optional.of(topic));

        topicService.delete("a");

        assertThat(topic.isActive()).isFalse();
        verify(topicRepository).save(topic);
    }
}
