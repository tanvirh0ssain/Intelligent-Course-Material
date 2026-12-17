package com.courseqa.document.parser;

import com.courseqa.document.DocumentProcessingException;
import com.courseqa.document.TextSection;
import com.courseqa.domain.FileType;
import org.springframework.stereotype.Component;

import java.nio.ByteBuffer;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.List;

@Component
public class TextDocumentParser implements DocumentParser {

    @Override
    public FileType supportedType() {
        return FileType.TXT;
    }

    public List<TextSection> parse(byte[] content) {
        return parseUtf8(content);
    }

    static List<TextSection> parseUtf8(byte[] content) {
        try {
            String text = StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPLACE)
                    .onUnmappableCharacter(CodingErrorAction.REPLACE)
                    .decode(ByteBuffer.wrap(content))
                    .toString();
            if (!text.isEmpty() && text.charAt(0) == '\uFEFF') {
                text = text.substring(1);
            }
            return List.of(new TextSection(null, text));
        } catch (Exception ex) {
            throw new DocumentProcessingException("Could not read this text file as UTF-8.", ex);
        }
    }
}
