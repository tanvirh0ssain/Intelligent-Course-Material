package com.courseqa.document.parser;

import com.courseqa.document.DocumentProcessingException;
import com.courseqa.document.TextSection;
import com.courseqa.domain.FileType;
import org.apache.poi.xwpf.usermodel.IBodyElement;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFTable;
import org.apache.poi.xwpf.usermodel.XWPFTableCell;
import org.apache.poi.xwpf.usermodel.XWPFTableRow;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;
import java.util.ArrayList;
import java.util.List;

@Component
public class DocxDocumentParser implements DocumentParser {

    @Override
    public FileType supportedType() {
        return FileType.DOCX;
    }

    @Override
    public List<TextSection> parse(byte[] content) {
        try (XWPFDocument document = new XWPFDocument(new ByteArrayInputStream(content))) {
            StringBuilder text = new StringBuilder();
            for (IBodyElement element : document.getBodyElements()) {
                if (element instanceof XWPFParagraph paragraph) {
                    String paragraphText = paragraph.getText();
                    if (paragraphText != null && !paragraphText.isBlank()) {
                        text.append(paragraphText.trim()).append("\n\n");
                    }
                } else if (element instanceof XWPFTable table) {
                    for (XWPFTableRow row : table.getRows()) {
                        List<String> cells = new ArrayList<>();
                        for (XWPFTableCell cell : row.getTableCells()) {
                            cells.add(cell.getText().trim());
                        }
                        text.append(String.join(" | ", cells)).append("\n");
                    }
                    text.append("\n");
                }
            }
            return List.of(new TextSection(null, text.toString()));
        } catch (Exception ex) {
            throw new DocumentProcessingException("Could not read this DOCX file. The file may be corrupt or unsupported.", ex);
        }
    }
}
