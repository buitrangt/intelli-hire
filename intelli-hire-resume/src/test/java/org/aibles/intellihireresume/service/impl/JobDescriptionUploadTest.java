package org.aibles.intellihireresume.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.startsWith;
import static org.mockito.Mockito.*;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import org.aibles.intellihireresume.dto.response.JobDescriptionResponse;
import org.aibles.intellihireresume.entity.JobDescription;
import org.aibles.intellihireresume.entity.enums.FileType;
import org.aibles.intellihireresume.entity.enums.JdSourceType;
import org.aibles.intellihireresume.entity.enums.JdStatus;
import org.aibles.intellihireresume.exception.BaseException;
import org.aibles.intellihireresume.exception.ErrorCode;
import org.aibles.intellihireresume.mapper.JobDescriptionMapper;
import org.aibles.intellihireresume.repository.JobDescriptionRepository;
import org.aibles.intellihireresume.service.extract.TextExtractor;
import org.aibles.intellihireresume.service.storage.ObjectStorageService;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

/** Upload path of JobDescriptionServiceImpl, with the real TextExtractor on real PDF / DOCX bytes. */
@ExtendWith(MockitoExtension.class)
class JobDescriptionUploadTest {

    private static final String USER = "u1";

    @Mock JobDescriptionRepository jdRepository;
    @Mock JobDescriptionMapper jdMapper;
    @Mock org.springframework.context.ApplicationEventPublisher events;
    @Mock ObjectStorageService storage;
    @Spy TextExtractor textExtractor = new TextExtractor();
    @InjectMocks JobDescriptionServiceImpl service;

    private static byte[] pdf(String... lines) throws IOException {
        try (PDDocument doc = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PDPage page = new PDPage();
            doc.addPage(page);
            try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
                cs.beginText();
                cs.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
                cs.newLineAtOffset(50, 700);
                for (String line : lines) {
                    cs.showText(line);
                    cs.newLineAtOffset(0, -20);
                }
                cs.endText();
            }
            doc.save(out);
            return out.toByteArray();
        }
    }

    private static byte[] docx(String... paragraphs) throws IOException {
        try (XWPFDocument doc = new XWPFDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            for (String p : paragraphs) {
                doc.createParagraph().createRun().setText(p);
            }
            doc.write(out);
            return out.toByteArray();
        }
    }

    private JobDescription savedJd() {
        ArgumentCaptor<JobDescription> captor = ArgumentCaptor.forClass(JobDescription.class);
        verify(jdRepository).save(captor.capture());
        return captor.getValue();
    }

    private void storageAndDbWork() {
        when(storage.bucket()).thenReturn("resumes");
        when(storage.put(anyString(), any(), anyLong(), anyString())).thenReturn("etag");
        when(jdRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(jdMapper.toResponse(any())).thenReturn(mock(JobDescriptionResponse.class));
    }

    @Test
    void pdf_extractsTextAndStoresFile() throws IOException {
        storageAndDbWork();
        MockMultipartFile file = new MockMultipartFile("file", "jd.pdf", "application/pdf",
                pdf("Backend Developer (Java)", "Must have: Java, Spring Boot"));

        service.upload(USER, "Backend Java", "FPT", file);

        JobDescription jd = savedJd();
        assertThat(jd.getRawText()).isEqualTo("Backend Developer (Java)\nMust have: Java, Spring Boot");
        assertThat(jd.getSourceType()).isEqualTo(JdSourceType.FILE);
        assertThat(jd.getFileType()).isEqualTo(FileType.PDF);
        assertThat(jd.getStatus()).isEqualTo(JdStatus.UPLOADED);
        assertThat(jd.getUserId()).isEqualTo(USER);
        assertThat(jd.isTextTruncated()).isFalse();
        verify(storage).put(startsWith("job-descriptions/u1/"), any(), anyLong(), eq(FileType.PDF.getMimeType()));
    }

    @Test
    void docx_extractsVietnameseText() throws IOException {
        storageAndDbWork();
        MockMultipartFile file = new MockMultipartFile("file", "mo-ta.docx", FileType.DOCX.getMimeType(),
                docx("Lập trình viên Backend", "Yêu cầu: Java, PostgreSQL"));

        service.upload(USER, "Backend", null, file);

        JobDescription jd = savedJd();
        assertThat(jd.getRawText()).contains("Lập trình viên Backend", "Yêu cầu: Java, PostgreSQL");
        assertThat(jd.getFileType()).isEqualTo(FileType.DOCX);
    }

    @Test
    void longText_isCutAndFlagged() throws IOException {
        storageAndDbWork();
        String longParagraph = "x".repeat(JobDescriptionServiceImpl.MAX_TEXT_CHARS + 500);
        MockMultipartFile file = new MockMultipartFile("file", "long.docx", FileType.DOCX.getMimeType(),
                docx(longParagraph));

        service.upload(USER, "Long JD", null, file);

        JobDescription jd = savedJd();
        assertThat(jd.getRawText()).hasSize(JobDescriptionServiceImpl.MAX_TEXT_CHARS);
        assertThat(jd.isTextTruncated()).isTrue();
    }

    @Test
    void wrongExtension_throwsJd003() {
        MockMultipartFile file = new MockMultipartFile("file", "jd.txt", "text/plain", "Java".getBytes());

        assertThatThrownBy(() -> service.upload(USER, "JD", null, file))
                .isInstanceOf(BaseException.class).extracting("errorCode").isEqualTo(ErrorCode.JD_003);
        verifyNoInteractions(storage);
    }

    @Test
    void over5Mb_throwsJd003() {
        MockMultipartFile file = new MockMultipartFile("file", "big.pdf", "application/pdf",
                new byte[(int) JobDescriptionServiceImpl.MAX_FILE_BYTES + 1]);

        assertThatThrownBy(() -> service.upload(USER, "JD", null, file))
                .isInstanceOf(BaseException.class).extracting("errorCode").isEqualTo(ErrorCode.JD_003);
        verifyNoInteractions(storage);
    }

    @Test
    void corruptPdf_throwsJd003() {
        MockMultipartFile file = new MockMultipartFile("file", "jd.pdf", "application/pdf", "not a pdf".getBytes());

        assertThatThrownBy(() -> service.upload(USER, "JD", null, file))
                .isInstanceOf(BaseException.class).extracting("errorCode").isEqualTo(ErrorCode.JD_003);
        verifyNoInteractions(storage);
    }

    @Test
    void pdfWithoutText_throwsJd004() throws IOException {
        MockMultipartFile file = new MockMultipartFile("file", "scan.pdf", "application/pdf", pdf());

        assertThatThrownBy(() -> service.upload(USER, "JD", null, file))
                .isInstanceOf(BaseException.class).extracting("errorCode").isEqualTo(ErrorCode.JD_004);
    }

    @Test
    void blankTitle_throwsCom001() throws IOException {
        MockMultipartFile file = new MockMultipartFile("file", "jd.pdf", "application/pdf", pdf("Java"));

        assertThatThrownBy(() -> service.upload(USER, " ", null, file))
                .isInstanceOf(BaseException.class).extracting("errorCode").isEqualTo(ErrorCode.COM_001);
    }

    @Test
    void dbFailure_removesStoredObject() throws IOException {
        when(storage.bucket()).thenReturn("resumes");
        when(storage.put(anyString(), any(), anyLong(), anyString())).thenReturn("etag");
        when(jdRepository.save(any())).thenThrow(new IllegalStateException("db down"));
        MockMultipartFile file = new MockMultipartFile("file", "jd.pdf", "application/pdf", pdf("Java"));

        assertThatThrownBy(() -> service.upload(USER, "JD", null, file)).isInstanceOf(IllegalStateException.class);
        verify(storage).delete(eq("resumes"), startsWith("job-descriptions/u1/"));
    }
}
