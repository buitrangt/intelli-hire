package org.intellihirequestion.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import org.intellihirequestion.dto.request.ModerationStatusRequest;
import org.intellihirequestion.dto.request.ResubmitQuestionRequest;
import org.intellihirequestion.entity.Question;
import org.intellihirequestion.entity.enums.QuestionStatus;
import org.intellihirequestion.exception.BaseException;
import org.intellihirequestion.exception.ErrorCode;
import org.intellihirequestion.repository.QuestionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class QuestionModerationServiceImplTest {

    @Mock QuestionRepository questionRepository;
    @Mock QuestionSupport support;
    @Mock RandomQuestionPool randomPool;
    @InjectMocks QuestionModerationServiceImpl moderationService;

    Question rejected;

    @BeforeEach
    void setUp() {
        rejected = QuestionServiceImplTest.question("q1", QuestionStatus.REJECTED, "owner");
        rejected.setRejectionReason("too vague");
    }

    private static ModerationStatusRequest status(QuestionStatus status, String reason) {
        ModerationStatusRequest request = new ModerationStatusRequest();
        request.setStatus(status);
        request.setRejectionReason(reason);
        return request;
    }

    @Test
    void resubmit_ownerOfRejected_goesBackToPendingAndClearsReason() {
        when(support.findActive("q1")).thenReturn(rejected);

        moderationService.resubmit("q1", "owner", null);

        assertThat(rejected.getStatus()).isEqualTo(QuestionStatus.PENDING);
        assertThat(rejected.getRejectionReason()).isNull();
        verify(questionRepository).save(rejected);
    }

    @Test
    void resubmit_withFixes_appliesThemAfterValidation() {
        when(support.findActive("q1")).thenReturn(rejected);
        ResubmitQuestionRequest changes = new ResubmitQuestionRequest();
        changes.setQuestionText("  Clearer question?  ");
        changes.setTagIds(List.of("tag1"));

        moderationService.resubmit("q1", "owner", changes);

        verify(support).validateReferences(null, null, List.of("tag1"));
        verify(support).replaceTags("q1", List.of("tag1"));
        assertThat(rejected.getQuestionText()).isEqualTo("Clearer question?");
        assertThat(rejected.getTopicId()).isEqualTo("t");
    }

    @Test
    void resubmit_notOwner_throwsQue403() {
        when(support.findActive("q1")).thenReturn(rejected);

        assertThatThrownBy(() -> moderationService.resubmit("q1", "someone-else", null))
                .isInstanceOf(BaseException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.QUE_403);
        verify(questionRepository, never()).save(any());
    }

    @ParameterizedTest
    @EnumSource(value = QuestionStatus.class, names = {"PENDING", "APPROVED", "ARCHIVED"})
    void resubmit_notRejected_throwsQue409(QuestionStatus current) {
        Question question = QuestionServiceImplTest.question("q1", current, "owner");
        when(support.findActive("q1")).thenReturn(question);

        assertThatThrownBy(() -> moderationService.resubmit("q1", "owner", null))
                .isInstanceOf(BaseException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.QUE_409);
        assertThat(question.getStatus()).isEqualTo(current);
    }

    @Test
    void setStatus_rejected_keepsReasonAndEvictsRandomCache() {
        Question pending = QuestionServiceImplTest.question("q1", QuestionStatus.PENDING, "owner");
        when(questionRepository.findById("q1")).thenReturn(Optional.of(pending));

        moderationService.setStatus("q1", status(QuestionStatus.REJECTED, "  duplicate "));

        assertThat(pending.getStatus()).isEqualTo(QuestionStatus.REJECTED);
        assertThat(pending.getRejectionReason()).isEqualTo("duplicate");
        verify(randomPool).evictAll();
    }

    @ParameterizedTest
    @EnumSource(value = QuestionStatus.class, names = {"PENDING", "APPROVED", "ARCHIVED"})
    void setStatus_anyNonRejected_dropsReason(QuestionStatus target) {
        when(questionRepository.findById("q1")).thenReturn(Optional.of(rejected));

        moderationService.setStatus("q1", status(target, "ignored"));

        assertThat(rejected.getStatus()).isEqualTo(target);
        assertThat(rejected.getRejectionReason()).isNull();
        verify(randomPool).evictAll();
    }

    @Test
    void setStatus_unknownQuestion_throwsQue001() {
        when(questionRepository.findById("x")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> moderationService.setStatus("x", status(QuestionStatus.APPROVED, null)))
                .extracting("errorCode").isEqualTo(ErrorCode.QUE_001);
        verify(randomPool, never()).evictAll();
    }

    @ParameterizedTest
    @EnumSource(value = QuestionStatus.class, names = {"PENDING", "REJECTED"})
    void withdraw_ownerOfPendingOrRejected_deletesForGood(QuestionStatus current) {
        Question q = QuestionServiceImplTest.question("q1", current, "owner");
        when(support.findActive("q1")).thenReturn(q);

        moderationService.withdraw("q1", "owner");

        verify(questionRepository).delete(q);
    }

    @Test
    void withdraw_notOwner_throwsQue403AndKeepsIt() {
        when(support.findActive("q1")).thenReturn(rejected);

        assertThatThrownBy(() -> moderationService.withdraw("q1", "someone-else"))
                .isInstanceOfSatisfying(BaseException.class, e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.QUE_403));
        verify(questionRepository, never()).delete(any(Question.class));
    }

    @ParameterizedTest
    @EnumSource(value = QuestionStatus.class, names = {"APPROVED", "ARCHIVED"})
    void withdraw_approvedOrArchived_throwsQue012AndKeepsIt(QuestionStatus current) {
        Question q = QuestionServiceImplTest.question("q1", current, "owner");
        when(support.findActive("q1")).thenReturn(q);

        assertThatThrownBy(() -> moderationService.withdraw("q1", "owner"))
                .isInstanceOfSatisfying(BaseException.class, e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.QUE_012));
        verify(questionRepository, never()).delete(any(Question.class));
    }
}
