package com.courseqa.qa;

import com.courseqa.dto.QaDtos.HighlightSegment;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class HighlightServiceTest {

    private final HighlightService service = new HighlightService();

    @Test
    void extractsMeaningfulTermsAndDropsStopwords() {
        List<String> terms = service.extractTerms("What is the difference between process and thread?");
        assertThat(terms).containsExactly("process", "thread");
    }

    @Test
    void fallsBackToNormalizedQueryWhenAllWordsAreStopwords() {
        List<String> terms = service.extractTerms("what is the");
        assertThat(terms).containsExactly("what is the");
    }

    @Test
    void highlightSegmentsReconstructSnippetAndMarkMatches() {
        String snippet = "A process contains threads. Each process owns memory.";
        List<HighlightSegment> segments = service.highlight(snippet, List.of("process", "threads"));

        StringBuilder rebuilt = new StringBuilder();
        boolean highlighted = false;
        for (HighlightSegment segment : segments) {
            rebuilt.append(segment.text());
            highlighted = highlighted || segment.highlighted();
        }
        assertThat(rebuilt.toString()).isEqualTo(snippet);
        assertThat(highlighted).isTrue();
        assertThat(segments.stream().filter(HighlightSegment::highlighted).map(HighlightSegment::text).toList())
                .contains("process", "threads");
    }

    @Test
    void snippetCentersAroundFirstMatchAndAddsEllipses() {
        String text = "alpha ".repeat(100) + "thread " + "omega ".repeat(100);
        String snippet = service.buildSnippet(text, List.of("thread"), 200);
        assertThat(snippet).contains("thread");
        assertThat(snippet.startsWith("...")).isTrue();
        assertThat(snippet.endsWith("...")).isTrue();
        assertThat(snippet.length()).isLessThan(260);
    }

    @Test
    void normalizeForMatchTrimsPunctuationAndWhitespace() {
        assertThat(service.normalizeForMatch("  What   is De Morgan's law?  "))
                .isEqualTo("what is de morgan's law");
    }
}
