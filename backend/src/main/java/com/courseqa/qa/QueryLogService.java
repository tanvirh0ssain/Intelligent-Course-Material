package com.courseqa.qa;

import com.courseqa.common.ApiException;
import com.courseqa.common.PageResponse;
import com.courseqa.common.PageUtils;
import com.courseqa.common.TimeUtil;
import com.courseqa.document.DocumentChunkRepository;
import com.courseqa.document.DocumentRepository;
import com.courseqa.domain.QuerySourceType;
import com.courseqa.dto.QaDtos.QueryLogSummary;
import com.courseqa.dto.QaDtos.SourceSnapshot;
import com.courseqa.faq.FaqRepository;
import com.courseqa.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class QueryLogService {

    private final QueryLogRepository queryLogRepository;
    private final QueryLogSourceRepository queryLogSourceRepository;
    private final UserRepository userRepository;
    private final FaqRepository faqRepository;
    private final DocumentRepository documentRepository;
    private final DocumentChunkRepository chunkRepository;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public Long log(Long userId, String queryText, String mode, String answerText,
                    List<SourceSnapshot> snapshots, int latencyMs) {
        QueryLog log = new QueryLog();
        log.setUser(userRepository.getReferenceById(userId));
        log.setQueryText(truncate(queryText, 500));
        log.setMode(mode);
        log.setAnswerText(answerText);
        log.setResultCount(snapshots == null ? 0 : snapshots.size());
        log.setLatencyMs(Math.max(0, latencyMs));
        log.setCreatedAt(TimeUtil.nowUtc());
        QueryLog saved = queryLogRepository.saveAndFlush(log);

        if (snapshots != null && !snapshots.isEmpty()) {
            List<QueryLogSource> sources = new ArrayList<>();
            for (SourceSnapshot snapshot : snapshots) {
                QueryLogSource source = new QueryLogSource();
                source.setQueryLog(saved);
                source.setSourceType(QuerySourceType.valueOf(snapshot.sourceType()));
                if (snapshot.faqId() != null) {
                    source.setFaq(faqRepository.getReferenceById(snapshot.faqId()));
                }
                if (snapshot.documentId() != null) {
                    source.setDocument(documentRepository.getReferenceById(snapshot.documentId()));
                }
                if (snapshot.chunkId() != null) {
                    source.setChunk(chunkRepository.getReferenceById(snapshot.chunkId()));
                }
                source.setTitleSnapshot(truncate(snapshot.title(), 255));
                source.setLocatorSnapshot(truncate(snapshot.locator(), 100));
                source.setSnippetSnapshot(truncate(snapshot.snippet(), 1000));
                source.setRankNo(snapshot.rankNo());
                source.setScore(BigDecimal.valueOf(snapshot.score()).setScale(4, RoundingMode.HALF_UP));
                source.setCreatedAt(TimeUtil.nowUtc());
                sources.add(source);
            }
            queryLogSourceRepository.saveAll(sources);
        }
        return saved.getId();
    }

    @Transactional(readOnly = true)
    public PageResponse<QueryLogSummary> history(Long userId, int page, int size) {
        Pageable pageable = PageUtils.pageable(page, size,
                Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id")));
        Page<QueryLog> logs = queryLogRepository.findByUser_Id(userId, pageable);
        List<Long> logIds = logs.getContent().stream().map(QueryLog::getId).toList();
        Map<Long, List<QueryLogSource>> sourcesByLog = new HashMap<>();
        if (!logIds.isEmpty()) {
            for (QueryLogSource source : queryLogSourceRepository
                    .findByQueryLog_IdInOrderByQueryLog_IdAscRankNoAsc(logIds)) {
                sourcesByLog.computeIfAbsent(source.getQueryLog().getId(), ignored -> new ArrayList<>()).add(source);
            }
        }
        List<QueryLogSummary> content = logs.getContent().stream()
                .map(log -> toSummary(log, sourcesByLog.getOrDefault(log.getId(), List.of())))
                .toList();
        return PageResponse.of(content, logs);
    }

    @Transactional(readOnly = true)
    public QueryLogSummary detail(Long userId, Long logId) {
        QueryLog log = queryLogRepository.findById(logId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Query history entry not found."));
        if (!log.getUser().getId().equals(userId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "You can only view your own query history.");
        }
        List<QueryLogSource> sources = queryLogSourceRepository.findByQueryLog_IdOrderByRankNoAsc(logId);
        return toSummary(log, sources);
    }

    private QueryLogSummary toSummary(QueryLog log, List<QueryLogSource> sources) {
        List<SourceSnapshot> snapshots = sources.stream()
                .map(source -> new SourceSnapshot(
                        source.getSourceType().name(),
                        source.getFaqId(),
                        source.getDocumentId(),
                        source.getChunkId(),
                        source.getTitleSnapshot(),
                        source.getLocatorSnapshot(),
                        source.getSnippetSnapshot(),
                        source.getRankNo(),
                        source.getScore() == null ? 0.0 : source.getScore().doubleValue()
                ))
                .toList();
        return new QueryLogSummary(
                log.getId(),
                log.getQueryText(),
                log.getMode(),
                log.getResultCount(),
                log.getLatencyMs(),
                log.getCreatedAt(),
                snapshots
        );
    }

    private String truncate(String value, int max) {
        if (value == null) {
            return null;
        }
        return value.length() <= max ? value : value.substring(0, max);
    }
}
