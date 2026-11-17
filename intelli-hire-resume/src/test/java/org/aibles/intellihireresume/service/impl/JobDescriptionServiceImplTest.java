package org.aibles.intellihireresume.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.Optional;
import org.aibles.intellihireresume.dto.request.CreateJobDescriptionRequest;
import org.aibles.intellihireresume.dto.request.UpdateJobDescriptionRequest;
import org.aibles.intellihireresume.dto.response.JobDescriptionResponse;
import org.aibles.intellihireresume.entity.JobDescription;
import org.aibles.intellihireresume.entity.enums.JdSourceType;
import org.aibles.intellihireresume.entity.enums.JdStatus;
import org.aibles.intellihireresume.exception.BaseException;
import org.aibles.intellihireresume.exception.ErrorCode;
import org.aibles.intellihireresume.mapper.JobDescriptionMapper;
import org.aibles.intellihireresume.repository.JobDescriptionRepository;
import org.aibles.intellihireresume.service.parse.ParseJobQueuedEvent;
import org.aibles.intellihireresume.service.parse.QueuedWorkType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

@ExtendWith(MockitoExtension.class)
class JobDescriptionServiceImplTest {

    private static final String USER = "u1";
    private static final String JD = "jd1";

    @Mock JobDescriptionRepository jdRepository;
    @Mock JobDescriptionMapper jdMapper;
    @Mock org.springframework.context.ApplicationEventPublisher events;
    @InjectMocks JobDescriptionServiceImpl service;

    private static CreateJobDescriptionRequest createReq(String text) {
        CreateJobDescriptionRequest r = new CreateJobDescriptionRequest();
        r.setTitle(" Backend Java ");
        r.setCompanyName(" ");
        r.setRawText(text);
        return r;
    }

    private static UpdateJobDescriptionRequest updateReq(String text) {
        UpdateJobDescriptionRequest r = new UpdateJobDescriptionRequest();
        r.setTitle("Backend Java - FPT");
        r.setCompanyName("FPT");
        r.setRawText(text);
        return r;
    }

    private JobDescription owned(JdStatus status) {
        JobDescription jd = JobDescription.builder().userId(USER).title("t").sourceType(JdSourceType.TEXT)
                .rawText("Java, Spring Boot").status(status)
                .requirements(new JobDescription.Requirements("Dev", "MID", List.of(), List.of(), List.of(), null, "en"))
                .build();
        jd.setId(JD);
        when(jdRepository.findByIdAndUserIdAndStatusNot(JD, USER, JdStatus.DELETED)).thenReturn(Optional.of(jd));
        return jd;
    }

    @Test
    void create_savesTextJdForCallerAsUploaded() {
        when(jdRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(jdMapper.toResponse(any())).thenReturn(mock(JobDescriptionResponse.class));

        service.create(USER, createReq("  We need   Java\r\n\r\n\r\n\r\nand Spring  "));

        ArgumentCaptor<JobDescription> captor = ArgumentCaptor.forClass(JobDescription.class);
        verify(jdRepository).save(captor.capture());
        JobDescription saved = captor.getValue();
        assertThat(saved.getUserId()).isEqualTo(USER);
        assertThat(saved.getTitle()).isEqualTo("Backend Java");
        assertThat(saved.getCompanyName()).isNull();
        assertThat(saved.getSourceType()).isEqualTo(JdSourceType.TEXT);
        assertThat(saved.getStatus()).isEqualTo(JdStatus.UPLOADED);
        assertThat(saved.getRawText()).isEqualTo("We need Java\n\nand Spring");
    }

    @Test
    void create_blankText_throwsJd004() {
        assertThatThrownBy(() -> service.create(USER, createReq("   \n ")))
                .isInstanceOf(BaseException.class).extracting("errorCode").isEqualTo(ErrorCode.JD_004);
        verify(jdRepository, never()).save(any());
    }

    @Test
    void create_textOverLimit_throwsJd004() {
        String tooLong = "a".repeat(JobDescriptionServiceImpl.MAX_TEXT_CHARS + 1);

        assertThatThrownBy(() -> service.create(USER, createReq(tooLong)))
                .isInstanceOf(BaseException.class).extracting("errorCode").isEqualTo(ErrorCode.JD_004);
    }

    @Test
    void get_otherUsersOrDeletedJd_throwsJd001() {
        when(jdRepository.findByIdAndUserIdAndStatusNot(JD, "intruder", JdStatus.DELETED)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.get("intruder", JD))
                .isInstanceOf(BaseException.class).extracting("errorCode").isEqualTo(ErrorCode.JD_001);
    }

    @Test
    void list_clampsPageSizeAndLeavesOutDeleted() {
        Page<JobDescription> empty = new PageImpl<>(List.of());
        when(jdRepository.findByUserIdAndStatusNot(any(), any(), any())).thenReturn(empty);

        service.list(USER, -3, 500);

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(jdRepository).findByUserIdAndStatusNot(eq(USER), eq(JdStatus.DELETED), captor.capture());
        assertThat(captor.getValue().getPageNumber()).isZero();
        assertThat(captor.getValue().getPageSize()).isEqualTo(JobDescriptionServiceImpl.MAX_PAGE_SIZE);
    }

    @Test
    void update_newText_resetsParse() {
        JobDescription jd = owned(JdStatus.PARSED);
        when(jdRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        service.update(USER, JD, updateReq("Java, Kafka"));

        assertThat(jd.getRawText()).isEqualTo("Java, Kafka");
        assertThat(jd.getStatus()).isEqualTo(JdStatus.UPLOADED);
        assertThat(jd.getRequirements()).isNull();
        assertThat(jd.getCompanyName()).isEqualTo("FPT");
        verify(events).publishEvent(new ParseJobQueuedEvent(JD, QueuedWorkType.PARSE_JD));
    }

    @Test
    void update_sameText_keepsParseResult() {
        JobDescription jd = owned(JdStatus.PARSED);
        when(jdRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        service.update(USER, JD, updateReq("Java, Spring Boot"));

        assertThat(jd.getStatus()).isEqualTo(JdStatus.PARSED);
        assertThat(jd.getRequirements()).isNotNull();
        verifyNoInteractions(events);
    }

    @Test
    void reparse_failedJd_queuesAgain() {
        JobDescription jd = owned(JdStatus.FAILED);
        jd.setErrorMessage("AI request failed");
        when(jdRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        service.reparse(USER, JD);

        assertThat(jd.getStatus()).isEqualTo(JdStatus.UPLOADED);
        assertThat(jd.getErrorMessage()).isNull();
        verify(events).publishEvent(new ParseJobQueuedEvent(JD, QueuedWorkType.PARSE_JD));
    }

    @Test
    void reparse_whileParsing_throwsJd009() {
        owned(JdStatus.PARSING);

        assertThatThrownBy(() -> service.reparse(USER, JD))
                .isInstanceOf(BaseException.class).extracting("errorCode").isEqualTo(ErrorCode.JD_009);
        verifyNoInteractions(events);
    }

    @Test
    void reparse_otherUsersJd_throwsJd001() {
        when(jdRepository.findByIdAndUserIdAndStatusNot(JD, "intruder", JdStatus.DELETED)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.reparse("intruder", JD))
                .isInstanceOf(BaseException.class).extracting("errorCode").isEqualTo(ErrorCode.JD_001);
    }

    @Test
    void update_textWhileParsing_throwsJd009() {
        owned(JdStatus.PARSING);

        assertThatThrownBy(() -> service.update(USER, JD, updateReq("Different text")))
                .isInstanceOf(BaseException.class).extracting("errorCode").isEqualTo(ErrorCode.JD_009);
        verify(jdRepository, never()).save(any());
    }

    @Test
    void update_otherUsersJd_throwsJd001() {
        when(jdRepository.findByIdAndUserIdAndStatusNot(JD, "intruder", JdStatus.DELETED)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.update("intruder", JD, updateReq("x")))
                .isInstanceOf(BaseException.class).extracting("errorCode").isEqualTo(ErrorCode.JD_001);
    }

    @Test
    void delete_marksDeleted() {
        JobDescription jd = owned(JdStatus.PARSED);

        service.delete(USER, JD);

        assertThat(jd.getStatus()).isEqualTo(JdStatus.DELETED);
        verify(jdRepository).save(jd);
    }

    @Test
    void delete_otherUsersJd_throwsJd001() {
        when(jdRepository.findByIdAndUserIdAndStatusNot(JD, "intruder", JdStatus.DELETED)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.delete("intruder", JD))
                .isInstanceOf(BaseException.class).extracting("errorCode").isEqualTo(ErrorCode.JD_001);
        verify(jdRepository, never()).save(any());
    }
}
