package com.courseqa.document.parser;

import com.courseqa.document.TextSection;
import com.courseqa.domain.FileType;

import java.util.List;

public interface DocumentParser {

    FileType supportedType();

    List<TextSection> parse(byte[] content);
}
