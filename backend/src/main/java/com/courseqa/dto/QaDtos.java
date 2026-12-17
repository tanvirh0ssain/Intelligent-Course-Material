package com.courseqa.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.List;

public final class QaDtos {

    private QaDtos() {
    }

    public record QaSearchRequest(
            @NotBlank(message = "Query is required")
            @Size(min = 2, max = 500, message = "Query must be between 2 and 500 characters")
            String query,
            Long categoryId,
            @Min(value = 1, message = "topK must be between 1 and 20")
            @Max(value = 20, message = "topK must be between 1 and 20")
            Integer topK
    ) {
    }

    public record HighlightSegment(String text, boolean highlighted) {
    }

    public record FaqMatch(
            Long faqId,
            String question,
            String answer,
            Long categoryId,
            String categoryName,
            int priority,
            double score,
            int rankNo
    ) {
    }

    public record Passage(
            int rankNo,
            Long documentId,
            String documentTitle,
            Long categoryId,
            String categoryName,
            String fileType,
            Long chunkId,
            int chunkIndex,
            Integer pageNumber,
            String locator,
            double score,
            String snippet,
            List<HighlightSegment> highlightSegments
    ) {
    }

    public record AiAnswer(
            String text,
            String model,
            List<Integer> citations
    ) {
    }

    public record QaResponse(
            Long queryLogId,
            String query,
            Long categoryId,
            String mode,
            String message,
            List<FaqMatch> faqMatches,
            List<Passage> passages,
            AiAnswer answer,
            String fallbackNotice
    ) {
    }

    public record SourceSnapshot(
            String sourceType,
            Long faqId,
            Long documentId,
            Long chunkId,
            String title,
            String locator,
            String snippet,
            int rankNo,
            double score
    ) {
    }

    public record QueryLogSummary(
            Long id,
            String queryText,
            String mode,
            int resultCount,
            int latencyMs,
            LocalDateTime createdAt,
            List<SourceSnapshot> sources
    ) {
    }
}
