package com.courseqa.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class AdminDtos {

    private AdminDtos() {
    }

    public record TopQuery(String query, long count, long zeroResults) {
    }

    public record TopDocument(Long documentId, String title, long citationCount) {
    }

    public record RecentQuery(
            Long id,
            String username,
            String fullName,
            String queryText,
            String mode,
            int resultCount,
            LocalDateTime createdAt
    ) {
    }

    public record AnalyticsResponse(
            LocalDate from,
            LocalDate to,
            long totalQueries,
            long uniqueQueries,
            long zeroResultCount,
            double zeroResultRate,
            double avgLatencyMs,
            List<TopQuery> topQueries,
            List<TopDocument> topDocuments,
            List<RecentQuery> recentQueries
    ) {
    }
}
