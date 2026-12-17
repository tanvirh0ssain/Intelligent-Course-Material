package com.courseqa.document.parser;

import com.courseqa.document.DocumentProcessingException;
import com.courseqa.document.TextSection;
import com.courseqa.domain.FileType;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Component
public class ParserRegistry {

    private final Map<FileType, DocumentParser> parsers = new EnumMap<>(FileType.class);

    public ParserRegistry(List<DocumentParser> parserList) {
        for (DocumentParser parser : parserList) {
            parsers.put(parser.supportedType(), parser);
        }
    }

    public List<TextSection> parse(FileType type, byte[] content) {
        DocumentParser parser = parsers.get(type);
        if (parser == null) {
            throw new DocumentProcessingException("No parser is available for file type " + type + ".");
        }
        return parser.parse(content);
    }
}
