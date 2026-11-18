package org.aibles.intellihirequestion.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import org.aibles.intellihirequestion.dto.response.DifficultyResponse;
import org.aibles.intellihirequestion.dto.response.GeneratedQuestionResponse;
import org.aibles.intellihirequestion.dto.response.TopicResponse;
import org.aibles.intellihirequestion.dto.resume.PracticeProfile.PracticeItem;
import org.aibles.intellihirequestion.entity.Question;
import org.aibles.intellihirequestion.entity.Rubric;
import org.aibles.intellihirequestion.entity.Tag;
import org.aibles.intellihirequestion.entity.enums.QuestionStatus;
import org.aibles.intellihirequestion.entity.enums.QuestionType;
import org.aibles.intellihirequestion.repository.QuestionRepository;
import org.aibles.intellihirequestion.repository.RubricRepository;
import org.aibles.intellihirequestion.repository.TagRepository;
import org.aibles.intellihirequestion.specification.RandomQuestionFilter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PracticeFallbackPickerTest {

    private static final List<TopicResponse> TOPICS = List.of(new TopicResponse("tSpring", "Spring Boot", null, null, 1, true));
    private static final List<DifficultyResponse> DIFFICULTIES = List.of(new DifficultyResponse("d1", "EASY", 1, null));

    @Mock RandomQuestionPool pool;
    @Mock QuestionRepository questionRepository;
    @Mock TagRepository tagRepository;
    @Mock RubricRepository rubricRepository;
    PracticeFallbackPicker picker;

    @BeforeEach
    void setUp() {
        picker = new PracticeFallbackPicker(pool, questionRepository, tagRepository, rubricRepository, new Random(1));
        Tag kafka = Tag.builder().name("kafka").build();
        kafka.setId("tagKafka");
        when(tagRepository.findAll()).thenReturn(List.of(kafka));
        when(questionRepository.findByIdInAndActiveTrue(any())).thenAnswer(inv -> {
            List<String> ids = inv.getArgument(0);
            List<Question> rows = new ArrayList<>();
            for (String id : ids) {
                Question q = Question.builder().topicId(id.startsWith("s") ? "tSpring" : "tOther").difficultyId("d1")
                        .questionText("Text " + id).questionType(QuestionType.TECHNICAL)
                        .status(id.equals("k-pending") ? QuestionStatus.PENDING : QuestionStatus.APPROVED).build();
                q.setId(id);
                rows.add(q);
            }
            return rows;
        });
    }

    private static PracticeItem item(String skill, String topic) {
        return new PracticeItem(skill, topic, 1, "why " + skill, List.of("technical"), "MEDIUM");
    }

    @Test
    void picksByTagAndTopicName_inPlanOrder_withRubricHints() {
        when(pool.approvedIds(new RandomQuestionFilter(null, null, null, List.of("tagKafka")))).thenReturn(List.of("k1", "k2"));
        when(pool.approvedIds(new RandomQuestionFilter("tSpring", null, null, null))).thenReturn(List.of("s1"));
        Rubric rubric = Rubric.builder().questionId("s1").criteria("c").keywords(List.of("ACID")).hints(List.of("Think rollback")).build();
        when(rubricRepository.findByQuestionIdAndActiveTrue("s1")).thenReturn(Optional.of(rubric));

        List<GeneratedQuestionResponse> picked = picker.pick(List.of(item("KAFKA", null), item("Java", "Spring Boot")),
                3, null, null, TOPICS, DIFFICULTIES);

        assertThat(picked).hasSize(3);
        assertThat(picked).allSatisfy(q -> assertThat(q.isFallback()).isTrue());
        assertThat(picked.get(1).getQuestionId()).isEqualTo("s1");
        assertThat(picked.get(1).getSkill()).isEqualTo("Java");
        assertThat(picked.get(1).getTopicName()).isEqualTo("Spring Boot");
        assertThat(picked.get(1).getHints()).containsExactly("Think rollback");
        assertThat(picked.get(1).getKeywords()).containsExactly("ACID");
        assertThat(picked.get(0).getSkill()).isEqualTo("KAFKA");
        assertThat(picked.get(0).getDifficultyName()).isEqualTo("EASY");
    }

    @Test
    void noMatchingTagOrTopic_returnsEmpty() {
        assertThat(picker.pick(List.of(item("Rust", "Ownership")), 5, null, null, TOPICS, DIFFICULTIES)).isEmpty();
        verifyNoInteractions(pool, questionRepository);
    }

    @Test
    void staleNotApprovedRow_isDropped() {
        when(pool.approvedIds(any())).thenReturn(List.of("k-pending"));

        assertThat(picker.pick(List.of(item("kafka", null)), 2, null, null, TOPICS, DIFFICULTIES)).isEmpty();
    }
}
