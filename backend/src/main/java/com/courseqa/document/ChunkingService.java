package com.courseqa.document;

import com.courseqa.config.AppProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ChunkingService {

    static final int TARGET_CHARS = 900;
    static final int OVERLAP_CHARS = 120;
    static final int MAX_CHUNK_CHARS = 1500;

    private final AppProperties properties;

    public ChunkingResult chunk(List<TextSection> sections) {
        if (sections == null || sections.isEmpty()) {
            return new ChunkingResult("", List.of());
        }

        StringBuilder fullText = new StringBuilder();
        List<PageRange> pageRanges = new ArrayList<>();
        for (TextSection section : sections) {
            if (section == null) {
                continue;
            }
            String normalized = TextNormalizer.normalize(section.text());
            if (normalized.isBlank()) {
                continue;
            }
            if (fullText.length() > 0) {
                fullText.append("\n\n");
            }
            int start = fullText.length();
            fullText.append(normalized);
            int end = fullText.length();
            pageRanges.add(new PageRange(section.pageNumber(), start, end));
        }

        String text = fullText.toString();
        if (text.isBlank()) {
            return new ChunkingResult("", List.of());
        }

        List<ChunkDraft> drafts = new ArrayList<>();
        int length = text.length();
        int start = 0;
        int index = 0;
        while (start < length) {
            int end;
            if (length - start <= MAX_CHUNK_CHARS) {
                end = length;
            } else {
                end = Math.min(length, start + TARGET_CHARS);
                if (end < length) {
                    end = findBoundary(text, start, end);
                }
            }

            int trimmedStart = start;
            while (trimmedStart < end && Character.isWhitespace(text.charAt(trimmedStart))) {
                trimmedStart++;
            }
            int trimmedEnd = end;
            while (trimmedEnd > trimmedStart && Character.isWhitespace(text.charAt(trimmedEnd - 1))) {
                trimmedEnd--;
            }
            if (trimmedEnd > trimmedStart) {
                drafts.add(new ChunkDraft(
                        index++,
                        pageForOffset(trimmedStart, pageRanges),
                        trimmedStart,
                        trimmedEnd,
                        trimmedEnd - trimmedStart,
                        text.substring(trimmedStart, trimmedEnd)
                ));
                if (drafts.size() > properties.getStorage().getMaxChunks()) {
                    throw new DocumentProcessingException("The document is too large to index. Split it into smaller files.");
                }
            }

            if (end >= length) {
                break;
            }
            int next = Math.max(end - OVERLAP_CHARS, start + 1);
            if (next <= start) {
                next = end;
            }
            start = next;
        }

        return new ChunkingResult(text, drafts);
    }

    private int findBoundary(String text, int start, int end) {
        int min = start + TARGET_CHARS / 2;
        for (int i = end - 2; i >= min; i--) {
            if (text.charAt(i) == '\n' && text.charAt(i + 1) == '\n') {
                return i + 2;
            }
        }
        for (int i = end - 1; i >= min; i--) {
            char c = text.charAt(i);
            if (c == '.' || c == '!' || c == '?' || c == '\n' || c == '\u3002') {
                return i + 1;
            }
        }
        for (int i = end - 1; i >= min; i--) {
            if (Character.isWhitespace(text.charAt(i))) {
                return i;
            }
        }
        return end;
    }

    private Integer pageForOffset(int offset, List<PageRange> ranges) {
        for (PageRange range : ranges) {
            if (range.pageNumber != null && offset >= range.start && offset < range.end) {
                return range.pageNumber;
            }
        }
        for (PageRange range : ranges) {
            if (range.pageNumber != null && offset < range.end) {
                return range.pageNumber;
            }
        }
        for (int i = ranges.size() - 1; i >= 0; i--) {
            if (ranges.get(i).pageNumber != null) {
                return ranges.get(i).pageNumber;
            }
        }
        return null;
    }

    private record PageRange(Integer pageNumber, int start, int end) {
    }

    public record ChunkDraft(int index, Integer pageNumber, int startOffset, int endOffset,
                             int charCount, String text) {
    }

    public record ChunkingResult(String fullText, List<ChunkDraft> chunks) {
    }
}
