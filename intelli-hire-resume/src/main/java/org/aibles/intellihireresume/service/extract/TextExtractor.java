package org.aibles.intellihireresume.service.extract;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import lombok.extern.slf4j.Slf4j;
import org.aibles.intellihireresume.entity.enums.FileType;
import org.aibles.intellihireresume.exception.BaseException;
import org.aibles.intellihireresume.exception.ErrorCode;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.xwpf.extractor.XWPFWordExtractor;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.springframework.stereotype.Component;

/**
 * Turns a CV file into plain text: PDFBox for PDF, Apache POI for DOCX.
 * A scanned PDF (only images) has no text layer and comes back as an empty string;
 * the caller decides what to do with that.
 */
@Slf4j
@Component
public class TextExtractor {

    public String extract(byte[] content, FileType type) {
        try {
            String raw = switch (type) {
                case PDF -> fromPdf(content);
                case DOCX -> fromDocx(content);
            };
            return normalize(raw);
        } catch (IOException | RuntimeException e) {
            log.warn("Text extraction failed for a {} file: {}", type, e.toString());
            throw new BaseException(ErrorCode.FILE_006);
        }
    }

    private String fromPdf(byte[] content) throws IOException {
        try (PDDocument doc = Loader.loadPDF(content)) {
            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setSortByPosition(true);
            return stripper.getText(doc);
        }
    }

    private String fromDocx(byte[] content) throws IOException {
        try (XWPFDocument doc = new XWPFDocument(new ByteArrayInputStream(content));
             XWPFWordExtractor extractor = new XWPFWordExtractor(doc)) {
            return extractor.getText();
        }
    }

    /** Unifies line endings, trims each line and keeps at most one blank line in a row. */
    /**
     * Control characters are dropped first: some PDF exports (e.g. TopCV) put NUL (0x00) in the text,
     * and PostgreSQL refuses to store NUL in a TEXT column.
     */
    static String normalize(String text) {
        return text.replaceAll("[\\x00-\\x08\\x0E-\\x1F\\x7F]", "")
                .replace("\r\n", "\n").replace('\r', '\n')
                .replaceAll("[ \\t\\x0B\\f\\u00A0]+", " ")
                .replaceAll(" *\n *", "\n")
                .replaceAll("\n{3,}", "\n\n")
                .trim();
    }
}
