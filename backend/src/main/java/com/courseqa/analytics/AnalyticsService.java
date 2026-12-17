package com.courseqa.analytics;

import com.courseqa.common.ApiException;
import com.courseqa.dto.AdminDtos.AnalyticsResponse;
import com.courseqa.dto.AdminDtos.RecentQuery;
import com.courseqa.dto.AdminDtos.TopDocument;
import com.courseqa.dto.AdminDtos.TopQuery;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AnalyticsService {

    private final JdbcTemplate jdbcTemplate;

    public AnalyticsResponse queryAnalytics(LocalDate from, LocalDate to) {
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        LocalDate end = to == null ? today : to;
        LocalDate start = from == null ? end.minusDays(29) : from;
        if (start.isAfter(end)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR",
                    "The 'from' date must not be after the 'to' date.");
        }
        LocalDateTime startAt = start.atStartOfDay();
        LocalDateTime endAt = end.plusDays(1).atStartOfDay();

        long total = count("SELECT COUNT(*) FROM query_logs WHERE created_at >= ? AND created_at < ?", startAt, endAt);
        long unique = count("SELECT COUNT(DISTINCT LOWER(TRIM(query_text))) FROM query_logs WHERE created_at >= ? AND created_at < ?", startAt, endAt);
        long zero = count("SELECT COUNT(*) FROM query_logs WHERE created_at >= ? AND created_at < ? AND result_count = 0", startAt, endAt);

        Double avgLatency = jdbcTemplate.queryForObject(
                "SELECT COALESCE(AVG(latency_ms), 0) FROM query_logs WHERE created_at >= ? AND created_at < ?",
                Double.class, startAt, endAt);
        double avg = avgLatency == null ? 0.0 : avgLatency;
        double zeroRate = total == 0 ? 0.0 : (zero * 100.0) / total;

        List<TopQuery> topQueries = jdbcTemplate.query("""
                        SELECT LOWER(TRIM(query_text)) AS q, COUNT(*) AS c,
                               SUM(CASE WHEN result_count = 0 THEN 1 ELSE 0 END) AS z
                        FROM query_logs
                        WHERE created_at >= ? AND created_at < ?
                        GROUP BY LOWER(TRIM(query_text))
                        ORDER BY c DESC, q ASC
                        LIMIT 10
                        """,
                (rs, rowNum) -> new TopQuery(rs.getString("q"), rs.getLong("c"), rs.getLong("z")),
                startAt, endAt);

        List<TopDocument> topDocuments = jdbcTemplate.query("""
                        SELECT s.document_id AS document_id, MAX(s.title_snapshot) AS title,
                               COUNT(*) AS citation_count
                        FROM query_log_sources s
                        JOIN query_logs l ON l.id = s.query_log_id
                        WHERE s.source_type = 'CHUNK'
                          AND l.created_at >= ? AND l.created_at < ?
                        GROUP BY s.document_id
                        ORDER BY citation_count DESC, title ASC
                        LIMIT 10
                        """,
                (rs, rowNum) -> {
                    Object rawId = rs.getObject("document_id");
                    Long docId = rawId instanceof Number number ? number.longValue() : null;
                    return new TopDocument(docId, rs.getString("title"), rs.getLong("citation_count"));
                },
                startAt, endAt);

        List<RecentQuery> recentQueries = jdbcTemplate.query("""
                        SELECT l.id, u.username, u.full_name, l.query_text, l.mode,
                               l.result_count, l.created_at
                        FROM query_logs l
                        JOIN users u ON u.id = l.user_id
                        WHERE l.created_at >= ? AND l.created_at < ?
                        ORDER BY l.created_at DESC, l.id DESC
                        LIMIT 20
                        """,
                (rs, rowNum) -> {
                    Timestamp created = rs.getTimestamp("created_at");
                    return new RecentQuery(
                            rs.getLong("id"),
                            rs.getString("username"),
                            rs.getString("full_name"),
                            rs.getString("query_text"),
                            rs.getString("mode"),
                            rs.getInt("result_count"),
                            created == null ? null : created.toLocalDateTime()
                    );
                },
                startAt, endAt);

        return new AnalyticsResponse(
                start,
                end,
                total,
                unique,
                zero,
                round2(zeroRate),
                round2(avg),
                topQueries,
                topDocuments,
                recentQueries
        );
    }

    private long count(String sql, Object... args) {
        Long value = jdbcTemplate.queryForObject(sql, Long.class, args);
        return value == null ? 0L : value;
    }

    private double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
