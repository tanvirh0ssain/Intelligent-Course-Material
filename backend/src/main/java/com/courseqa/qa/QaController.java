package com.courseqa.qa;

import com.courseqa.common.PageResponse;
import com.courseqa.dto.QaDtos.QaResponse;
import com.courseqa.dto.QaDtos.QaSearchRequest;
import com.courseqa.dto.QaDtos.QueryLogSummary;
import com.courseqa.security.AuthPrincipal;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/qa")
@RequiredArgsConstructor
public class QaController {

    private final QaService qaService;
    private final QueryLogService queryLogService;

    @PostMapping("/search")
    public QaResponse search(@AuthenticationPrincipal AuthPrincipal principal,
                             @Valid @RequestBody QaSearchRequest request) {
        return qaService.search(principal, request);
    }

    @GetMapping("/history")
    public PageResponse<QueryLogSummary> history(
            @AuthenticationPrincipal AuthPrincipal principal,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return queryLogService.history(principal.id(), page, size);
    }

    @GetMapping("/history/{id}")
    public QueryLogSummary historyDetail(@AuthenticationPrincipal AuthPrincipal principal, @PathVariable Long id) {
        return queryLogService.detail(principal.id(), id);
    }
}
