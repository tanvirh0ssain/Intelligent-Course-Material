package com.courseqa.qa;

import com.courseqa.common.LikeUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Service;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class ChunkRetriever {

    private static final String BASE_SELECT = """
            SELECT c.id AS chunk_id, c.document_id, c.chunk_index, c.page_number, c.chunk_text,
                   d.title AS document_title, d.category_id, cat.name AS category_name,
                   d.file_type, d.updated_at,
            """;

    private final JdbcTemplate jdbcTemplate;

    private final RowMapper<ChunkHit> rowMapper = (rs, rowNum) -> {
        Number page = (Number) rs.getObject("page_number");
        Number category = (Number) rs.getObject("category_id");
        Timestamp updated = rs.getTimestamp("updated_at");
        return new ChunkHit(
                rs.getLong("chunk_id"),
                rs.getLong("document_id"),
                rs.getString("document_title"),
                category == null ? null : category.longValue(),
                rs.getString("category_name"),
                rs.getString("file_type"),
                rs.getInt("chunk_index"),
                page == null ? null : page.intValue(),
                rs.getString("chunk_text"),
                rs.getDouble("score"),
                updated == null ? null : updated.toLocalDateTime()
        );
    };

    public List<ChunkHit> search(String query, Long categoryId, int topK, List<String> terms) {
        List<ChunkHit> fullTextHits = fullTextSearch(query, categoryId, topK);
        if (!fullTextHits.isEmpty()) {
            return fullTextHits;
        }
        if (terms == null || terms.isEmpty()) {
            return List.of();
        }
        return fallbackSearch(categoryId, topK, terms);
    }

    private List<ChunkHit> fullTextSearch(String query, Long categoryId, int topK) {
        StringBuilder sql = new StringBuilder(BASE_SELECT);
        sql.append(" MATCH(c.chunk_text) AGAINST (? IN NATURAL LANGUAGE MODE) AS score ")
                .append("FROM document_chunks c ")
                .append("JOIN documents d ON d.id = c.document_id ")
                .append("JOIN course_categories cat ON cat.id = d.category_id ")
                .append("WHERE d.status = 'READY' ")
                .append("AND MATCH(c.chunk_text) AGAINST (? IN NATURAL LANGUAGE MODE) > 0 ");
        List<Object> args = new ArrayList<>();
        args.add(query);
        args.add(query);
        if (categoryId != null) {
            sql.append("AND d.category_id = ? ");
            args.add(categoryId);
        }
        sql.append("ORDER BY score DESC, d.updated_at DESC, d.id DESC, c.chunk_index ASC LIMIT ?");
        args.add(topK);
        return jdbcTemplate.query(sql.toString(), rowMapper, args.toArray());
    }

    private List<ChunkHit> fallbackSearch(Long categoryId, int topK, List<String> terms) {
        StringBuilder sql = new StringBuilder(BASE_SELECT);
        sql.append(" 0 AS score ")
                .append("FROM document_chunks c ")
                .append("JOIN documents d ON d.id = c.document_id ")
                .append("JOIN course_categories cat ON cat.id = d.category_id ")
                .append("WHERE d.status = 'READY' ");
        List<Object> args = new ArrayList<>();
        if (categoryId != null) {
            sql.append("AND d.category_id = ? ");
            args.add(categoryId);
        }
        sql.append("AND (");
        for (int i = 0; i < terms.size(); i++) {
            if (i > 0) {
                sql.append(" OR ");
            }
            sql.append("LOWER(c.chunk_text) LIKE ? ESCAPE '!'");
            args.add("%" + LikeUtils.escape(terms.get(i)) + "%");
        }
        sql.append(") LIMIT 300");

        List<ChunkHit> candidates = jdbcTemplate.query(sql.toString(), rowMapper, args.toArray());
        List<ChunkHit> scored = new ArrayList<>();
        for (ChunkHit hit : candidates) {
            String lower = hit.chunkText().toLowerCase(Locale.ROOT);
            int matchedTerms = 0;
            int frequency = 0;
            for (String term : terms) {
                int count = countOccurrences(lower, term);
                if (count > 0) {
                    matchedTerms++;
                    frequency += count;
                }
            }
            double coverage = (double) matchedTerms / terms.size();
            if (coverage < 0.5) {
                continue;
            }
            double score = coverage * 100.0 + Math.min(frequency, 20) * 0.5;
            scored.add(hit.withScore(score));
        }
        scored.sort((a, b) -> {
            int cmp = Double.compare(b.score(), a.score());
            if (cmp != 0) {
                return cmp;
            }
            if (a.updatedAt() != null && b.updatedAt() != null) {
                cmp = b.updatedAt().compareTo(a.updatedAt());
                if (cmp != 0) {
                    return cmp;
                }
            } else if (a.updatedAt() != null) {
                return -1;
            } else if (b.updatedAt() != null) {
                return 1;
            }
            cmp = Long.compare(b.documentId(), a.documentId());
            if (cmp != 0) {
                return cmp;
            }
            return Integer.compare(a.chunkIndex(), b.chunkIndex());
        });
        return scored.stream().limit(topK).toList();
    }

    private int countOccurrences(String text, String term) {
        if (term == null || term.isEmpty()) {
            return 0;
        }
        int count = 0;
        int from = 0;
        while (true) {
            int idx = text.indexOf(term, from);
            if (idx < 0) {
                return count;
            }
            count++;
            from = idx + term.length();
            if (count > 50) {
                return count;
            }
        }
    }

    public record ChunkHit(
            Long chunkId,
            Long documentId,
            String documentTitle,
            Long categoryId,
            String categoryName,
            String fileType,
            int chunkIndex,
            Integer pageNumber,
            String chunkText,
            double score,
            LocalDateTime updatedAt
    ) {
        ChunkHit withScore(double newScore) {
            return new ChunkHit(chunkId, documentId, documentTitle, categoryId, categoryName,
                    fileType, chunkIndex, pageNumber, chunkText, newScore, updatedAt);
        }
    }
}
