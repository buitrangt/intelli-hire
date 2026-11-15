package org.aibles.intellihireresume.service.extract;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import org.aibles.intellihireresume.entity.enums.FileType;
import org.aibles.intellihireresume.exception.BaseException;
import org.aibles.intellihireresume.exception.ErrorCode;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFTable;
import org.junit.jupiter.api.Test;

class TextExtractorTest {

    private final TextExtractor extractor = new TextExtractor();

    /** Builds a real PDF in memory with one line per entry. */
    private byte[] pdf(String... lines) throws IOException {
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

    @Test
    void pdf_returnsTextInReadingOrder() throws IOException {
        String text = extractor.extract(pdf("Nguyen Van A", "Java Developer", "Skills: Java, Spring Boot"), FileType.PDF);

        assertThat(text).isEqualTo("Nguyen Van A\nJava Developer\nSkills: Java, Spring Boot");
    }

    @Test
    void docx_returnsParagraphsAndTableCells_withVietnamese() throws IOException {
        byte[] docx;
        try (XWPFDocument doc = new XWPFDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            doc.createParagraph().createRun().setText("Phạm Văn Sơn");
            doc.createParagraph().createRun().setText("Lập trình viên Unity");
            XWPFTable table = doc.createTable(1, 2);
            table.getRow(0).getCell(0).setText("Kỹ năng");
            table.getRow(0).getCell(1).setText("C#, Unity");
            doc.write(out);
            docx = out.toByteArray();
        }

        String text = extractor.extract(docx, FileType.DOCX);

        assertThat(text).contains("Phạm Văn Sơn", "Lập trình viên Unity", "Kỹ năng", "C#, Unity");
    }

    @Test
    void pdfWithoutText_returnsEmpty() throws IOException {
        // A scanned CV is only images: no text layer, so nothing to read
        assertThat(extractor.extract(pdf(), FileType.PDF)).isEmpty();
    }

    @Test
    void corruptFile_throwsFile006() {
        byte[] garbage = "this is not a pdf".getBytes();

        assertThatThrownBy(() -> extractor.extract(garbage, FileType.PDF))
                .isInstanceOf(BaseException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.FILE_006);
        assertThatThrownBy(() -> extractor.extract(garbage, FileType.DOCX))
                .isInstanceOf(BaseException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.FILE_006);
    }

    @Test
    void normalize_collapsesSpacesAndBlankLines() {
        assertThat(TextExtractor.normalize("  A \t B \r\n\r\n\r\n\r\n  C  \n"))
                .isEqualTo("A B\n\nC");
    }

    @Test
    void normalize_dropsNulAndControlChars_keepsVietnamese() {
        assertThat(TextExtractor.normalize("Ph\u0000ạm V\u0001ăn\u007F Sơn\n\u0000Java"))
                .isEqualTo("Phạm Văn Sơn\nJava");
    }
}
