package com.courseqa.qa;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class FaqMatcher {

    private final JdbcTemplate jdbcTemplate;
    private final HighlightService highlightService;

    public List<FaqHit> findMatches(String query, Long categoryId, List<String> terms, int limit) {
        StringBuilder sql = new StringBuilder("""
                SELECT f.id, f.question, f.answer, f.priority, f.category_id,
                       COALESCE(c.name, 'General') AS category_name, f.updated_at
                FROM faqs f
                LEFT JOIN course_categories c ON c.id = f.category_id
                WHERE f.status = 'ACTIVE'
                """);
        List<Object> args = new ArrayList<>();
        if (categoryId != null) {
            sql.append(" AND (f.category_id = ? OR f.category_id IS NULL)");
            args.add(categoryId);
        }
        sql.append(" ORDER BY f.priority DESC, f.updated_at DESC, f.id DESC");

        List<FaqCandidate> candidates = jdbcTemplate.query(sql.toString(), (rs, rowNum) -> {
            Timestamp updated = rs.getTimestamp("updated_at");
            Long catId = null;
            Object rawCat = rs.getObject("category_id");
            if (rawCat instanceof Number number) {
                catId = number.longValue();
            }
            return new FaqCandidate(
                    rs.getLong("id"),
                    rs.getString("question"),
                    rs.getString("answer"),
                    rs.getInt("priority"),
                    catId,
                    rs.getString("category_name"),
                    updated == null ? null : updated.toLocalDateTime()
            );
        }, args.toArray());

        String normalizedQuery = highlightService.normalizeForMatch(query);
        List<Scored> scored = new ArrayList<>();
        for (FaqCandidate candidate : candidates) {
            ScoreResult result = score(candidate, normalizedQuery, terms);
            if (result != null) {
                scored.add(new Scored(candidate, result.score, result.exact));
            }
        }
        scored.sort((a, b) -> {
            int cmp = Double.compare(b.score, a.score);
            if (cmp != 0) {
                return cmp;
            }
            cmp = Integer.compare(b.candidate.priority, a.candidate.priority);
            if (cmp != 0) {
                return cmp;
            }
            if (a.candidate.updatedAt != null && b.candidate.updatedAt != null) {
                cmp = b.candidate.updatedAt.compareTo(a.candidate.updatedAt);
                if (cmp != 0) {
                    return cmp;
                }
            } else if (a.candidate.updatedAt != null) {
                return -1;
            } else if (b.candidate.updatedAt != null) {
                return 1;
            }
            return Long.compare(b.candidate.id, a.candidate.id);
        });

        return scored.stream()
                .limit(limit)
                .map(item -> new FaqHit(
                        item.candidate.id,
                        item.candidate.question,
                        item.candidate.answer,
                        item.candidate.categoryId,
                        item.candidate.categoryName,
                        item.candidate.priority,
                        item.score,
                        item.candidate.updatedAt
                ))
                .toList();
    }

    private ScoreResult score(FaqCandidate candidate, String normalizedQuery, List<String> terms) {
        String question = highlightService.normalizeForMatch(candidate.question);
        String answer = highlightService.normalizeForMatch(candidate.answer);

        boolean exact = !normalizedQuery.isEmpty() && question.equals(normalizedQuery);
        boolean contains = !exact && normalizedQuery.length() >= 4
                && (question.contains(normalizedQuery) || (question.length() >= 4 && normalizedQuery.contains(question)));

        double coverage = 0.0;
        if (!terms.isEmpty()) {
            double matchedWeight = 0.0;
            for (String term : terms) {
                if (question.contains(term)) {
                    matchedWeight += 2.0;
                }
                if (answer.contains(term)) {
                    matchedWeight += 1.0;
                }
            }
            coverage = matchedWeight / (terms.size() * 3.0);
        }

        if (exact) {
            return new ScoreResult(1000.0, true);
        }
        if (contains) {
            return new ScoreResult(500.0 + coverage * 100.0, false);
        }
        if (coverage >= 0.5) {
            return new ScoreResult(coverage * 100.0, false);
        }
        return null;
    }

    private record FaqCandidate(Long id, String question, String answer, int priority,
                                Long categoryId, String categoryName, LocalDateTime updatedAt) {
    }

    private record ScoreResult(double score, boolean exact) {
    }

    private record Scored(FaqCandidate candidate, double score, boolean exact) {
    }

    public record FaqHit(Long faqId, String question, String answer, Long categoryId,
                         String categoryName, int priority, double score, LocalDateTime updatedAt) {
    }
}
