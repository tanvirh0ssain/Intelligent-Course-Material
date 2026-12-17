package com.courseqa.qa;

import com.courseqa.category.CourseCategoryRepository;
import com.courseqa.common.ApiException;
import com.courseqa.dto.QaDtos.AiAnswer;
import com.courseqa.dto.QaDtos.FaqMatch;
import com.courseqa.dto.QaDtos.HighlightSegment;
import com.courseqa.dto.QaDtos.Passage;
import com.courseqa.dto.QaDtos.QaResponse;
import com.courseqa.dto.QaDtos.QaSearchRequest;
import com.courseqa.dto.QaDtos.SourceSnapshot;
import com.courseqa.qa.ChunkRetriever.ChunkHit;
import com.courseqa.qa.FaqMatcher.FaqHit;
import com.courseqa.qa.LlmClient.LlmPassage;
import com.courseqa.qa.LlmClient.LlmResult;
import com.courseqa.security.AuthPrincipal;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class QaService {

    private final FaqMatcher faqMatcher;
    private final ChunkRetriever chunkRetriever;
    private final HighlightService highlightService;
    private final LlmClient llmClient;
    private final QueryLogService queryLogService;
    private final CourseCategoryRepository categoryRepository;

    public QaResponse search(AuthPrincipal principal, QaSearchRequest request) {
        long started = System.nanoTime();
        String query = request.query() == null ? "" : request.query().trim();
        if (query.length() < 2 || query.length() > 500) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR",
                    "Query must be between 2 and 500 characters after trimming.");
        }
        int topK = request.topK() == null ? 8 : request.topK();
        if (topK < 1 || topK > 20) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "topK must be between 1 and 20.");
        }
        Long categoryId = request.categoryId();
        if (categoryId != null && !categoryRepository.existsById(categoryId)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Course category not found.");
        }

        List<String> terms = highlightService.extractTerms(query);
        List<FaqHit> faqHits = faqMatcher.findMatches(query, categoryId, terms, 3);
        List<ChunkHit> chunkHits = chunkRetriever.search(query, categoryId, topK, terms);

        List<FaqMatch> faqMatches = new ArrayList<>();
        List<SourceSnapshot> sourceSnapshots = new ArrayList<>();
        int rank = 1;
        for (FaqHit hit : faqHits) {
            double score = round(hit.score());
            faqMatches.add(new FaqMatch(
                    hit.faqId(), hit.question(), hit.answer(), hit.categoryId(), hit.categoryName(),
                    hit.priority(), score, rank));
            sourceSnapshots.add(new SourceSnapshot(
                    "FAQ", hit.faqId(), null, null, truncate(hit.question(), 255), "FAQ",
                    truncate(hit.answer(), 500), rank, score));
            rank++;
        }

        List<Passage> passages = new ArrayList<>();
        for (ChunkHit hit : chunkHits) {
            String snippet = highlightService.buildSnippet(hit.chunkText(), terms, 420);
            List<HighlightSegment> segments = highlightService.highlight(snippet, terms);
            String locator = "chunk " + (hit.chunkIndex() + 1)
                    + (hit.pageNumber() == null ? "" : " - p. " + hit.pageNumber());
            double score = round(hit.score());
            passages.add(new Passage(
                    rank, hit.documentId(), hit.documentTitle(), hit.categoryId(), hit.categoryName(),
                    hit.fileType(), hit.chunkId(), hit.chunkIndex(), hit.pageNumber(), locator,
                    score, snippet, segments));
            sourceSnapshots.add(new SourceSnapshot(
                    "CHUNK", null, hit.documentId(), hit.chunkId(),
                    truncate(hit.documentTitle(), 255), locator, truncate(snippet, 500), rank, score));
            rank++;
        }

        String mode;
        if (!faqMatches.isEmpty() && !passages.isEmpty()) {
            mode = "HYBRID";
        } else if (!faqMatches.isEmpty()) {
            mode = "FAQ";
        } else {
            mode = "FULLTEXT";
        }

        AiAnswer answer = null;
        String fallbackNotice = null;
        if (llmClient.isEnabled() && !passages.isEmpty()) {
            List<LlmPassage> llmPassages = new ArrayList<>();
            for (Passage passage : passages) {
                llmPassages.add(new LlmPassage(
                        passage.rankNo(), passage.documentTitle(), passage.locator(), passage.snippet()));
            }
            Optional<LlmResult> result = llmClient.synthesize(query, llmPassages);
            if (result.isPresent()) {
                mode = "LLM";
                answer = new AiAnswer(result.get().text(), result.get().model(), result.get().citations());
            } else {
                fallbackNotice = "AI summary is unavailable right now; showing the retrieved passages instead.";
            }
        }

        String message = null;
        if (faqMatches.isEmpty() && passages.isEmpty()) {
            message = "No relevant course material was found. Try different keywords or another category.";
        }

        int latencyMs = (int) Math.max(1, (System.nanoTime() - started) / 1_000_000L);
        Long queryLogId = null;
        try {
            queryLogId = queryLogService.log(
                    principal.id(), query, mode, answer == null ? null : answer.text(), sourceSnapshots, latencyMs);
        } catch (Exception ex) {
            log.warn("Could not persist query log for user {}: {}", principal.id(), ex.getMessage());
        }

        return new QaResponse(queryLogId, query, categoryId, mode, message,
                faqMatches, passages, answer, fallbackNotice);
    }

    private double round(double value) {
        return Math.round(value * 10000.0) / 10000.0;
    }

    private String truncate(String value, int max) {
        if (value == null) {
            return null;
        }
        return value.length() <= max ? value : value.substring(0, max);
    }
}
