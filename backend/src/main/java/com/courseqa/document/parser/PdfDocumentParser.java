package com.courseqa.document.parser;

import com.courseqa.document.DocumentProcessingException;
import com.courseqa.document.TextSection;
import com.courseqa.domain.FileType;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class PdfDocumentParser implements DocumentParser {

    @Override
    public FileType supportedType() {
        return FileType.PDF;
    }

    @Override
    public List<TextSection> parse(byte[] content) {
        try (PDDocument document = Loader.loadPDF(content)) {
            if (document.isEncrypted()) {
                throw new DocumentProcessingException("The PDF is encrypted or password-protected and cannot be read.");
            }
            PDFTextStripper stripper = new PDFTextStripper();
            List<TextSection> sections = new ArrayList<>();
            int pages = document.getNumberOfPages();
            for (int page = 1; page <= pages; page++) {
                stripper.setStartPage(page);
                stripper.setEndPage(page);
                String text = stripper.getText(document);
                if (text != null && !text.isBlank()) {
                    sections.add(new TextSection(page, text));
                }
            }
            return sections;
        } catch (DocumentProcessingException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new DocumentProcessingException("Could not read this PDF. The file may be corrupt or unsupported.", ex);
        }
    }
}
