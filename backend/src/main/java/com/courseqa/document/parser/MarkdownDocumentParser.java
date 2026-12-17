package com.courseqa.document.parser;

import com.courseqa.document.TextSection;
import com.courseqa.domain.FileType;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class MarkdownDocumentParser implements DocumentParser {

    @Override
    public FileType supportedType() {
        return FileType.MD;
    }

    @Override
    public List<TextSection> parse(byte[] content) {
        return TextDocumentParser.parseUtf8(content);
    }
}
