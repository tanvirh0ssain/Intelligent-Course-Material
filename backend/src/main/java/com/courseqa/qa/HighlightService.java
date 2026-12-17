package com.courseqa.qa;

import com.courseqa.dto.QaDtos.HighlightSegment;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class HighlightService {

    private static final Set<String> STOPWORDS = Set.of(
            "a", "an", "the", "is", "are", "was", "were", "be", "been", "being",
            "of", "to", "in", "on", "for", "with", "and", "or", "not", "no",
            "what", "which", "who", "whom", "whose", "when", "where", "why", "how",
            "does", "do", "did", "can", "could", "should", "would",
            "between", "about", "into", "from", "that", "this", "these", "those",
            "it", "its", "as", "at", "by", "if", "then", "than", "there",
            "their", "they", "you", "your", "i", "we", "our", "me", "my",
            "please", "explain", "describe", "tell", "difference"
    );

    public List<String> extractTerms(String query) {
        if (query == null || query.isBlank()) {
            return List.of();
        }
        String lower = query.toLowerCase(Locale.ROOT);
        String[] rawTokens = lower.split("[^\\p{L}\\p{N}_]+");
        LinkedHashSet<String> terms = new LinkedHashSet<>();
        for (String token : rawTokens) {
            if (token.length() >= 2 && !STOPWORDS.contains(token)) {
                terms.add(token);
            }
            if (terms.size() >= 10) {
                break;
            }
        }
        if (terms.isEmpty()) {
            String normalized = normalizeForMatch(query);
            if (!normalized.isEmpty()) {
                terms.add(normalized);
            }
        }
        return new ArrayList<>(terms);
    }

    public String normalizeForMatch(String value) {
        if (value == null) {
            return "";
        }
        String normalized = value.toLowerCase(Locale.ROOT)
                .replaceAll("\\s+", " ")
                .trim();
        return normalized.replaceAll("[\\s?!.]+$", "").trim();
    }

    public String buildSnippet(String text, List<String> terms, int maxLength) {
        if (text == null) {
            return "";
        }
        int length = text.length();
        if (length <= maxLength) {
            return text;
        }
        String lower = text.toLowerCase(Locale.ROOT);
        int first = -1;
        for (String term : terms) {
            if (term == null || term.isEmpty()) {
                continue;
            }
            int index = lower.indexOf(term);
            if (index >= 0 && (first < 0 || index < first)) {
                first = index;
            }
        }

        int start;
        int end;
        if (first < 0) {
            start = 0;
            end = Math.min(length, maxLength);
        } else {
            start = Math.max(0, first - 120);
            end = Math.min(length, start + maxLength);
            if (end - start < maxLength) {
                start = Math.max(0, end - maxLength);
            }
        }
        if (start > 0) {
            int space = text.indexOf(' ', start);
            if (space >= 0 && space < Math.max(first, start + 20) && space - start < 40) {
                start = space + 1;
            }
        }
        if (end < length) {
            int space = text.lastIndexOf(' ', end);
            if (space > start + maxLength / 2 && end - space < 40) {
                end = space;
            }
        }
        String snippet = text.substring(start, end).strip();
        if (start > 0) {
            snippet = "... " + snippet;
        }
        if (end < length) {
            snippet = snippet + " ...";
        }
        return snippet;
    }

    public List<HighlightSegment> highlight(String snippet, List<String> terms) {
        List<HighlightSegment> segments = new ArrayList<>();
        if (snippet == null || snippet.isEmpty()) {
            segments.add(new HighlightSegment("", false));
            return segments;
        }
        List<String> sortedTerms = terms.stream()
                .filter(term -> term != null && !term.isBlank())
                .map(term -> term.toLowerCase(Locale.ROOT))
                .distinct()
                .sorted(Comparator.comparingInt(String::length).reversed())
                .toList();
        if (sortedTerms.isEmpty()) {
            segments.add(new HighlightSegment(snippet, false));
            return segments;
        }

        String lower = snippet.toLowerCase(Locale.ROOT);
        int cursor = 0;
        int plainStart = 0;
        while (cursor < snippet.length()) {
            String matched = null;
            for (String term : sortedTerms) {
                if (lower.startsWith(term, cursor)) {
                    matched = term;
                    break;
                }
            }
            if (matched != null) {
                if (cursor > plainStart) {
                    segments.add(new HighlightSegment(snippet.substring(plainStart, cursor), false));
                }
                segments.add(new HighlightSegment(snippet.substring(cursor, cursor + matched.length()), true));
                cursor += matched.length();
                plainStart = cursor;
            } else {
                cursor++;
            }
        }
        if (plainStart < snippet.length()) {
            segments.add(new HighlightSegment(snippet.substring(plainStart), false));
        }
        if (segments.isEmpty()) {
            segments.add(new HighlightSegment(snippet, false));
        }
        return segments;
    }
}
