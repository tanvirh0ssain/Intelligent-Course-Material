package com.courseqa.faq;

import com.courseqa.common.PageResponse;
import com.courseqa.domain.FaqStatus;
import com.courseqa.dto.FaqDtos.FaqManaged;
import com.courseqa.dto.FaqDtos.FaqPublic;
import com.courseqa.dto.FaqDtos.FaqRequest;
import com.courseqa.dto.FaqDtos.FaqStatusRequest;
import com.courseqa.security.AuthPrincipal;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/faqs")
@RequiredArgsConstructor
public class FaqController {

    private final FaqService faqService;

    @GetMapping
    public PageResponse<FaqPublic> listPublic(
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return faqService.listPublic(categoryId, keyword, page, size);
    }

    @GetMapping("/manage")
    @PreAuthorize("hasAnyRole('INSTRUCTOR', 'ADMIN')")
    public PageResponse<FaqManaged> listManage(
            @AuthenticationPrincipal AuthPrincipal principal,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) FaqStatus status,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return faqService.listManage(principal, categoryId, status, keyword, page, size);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('INSTRUCTOR', 'ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public FaqManaged create(@AuthenticationPrincipal AuthPrincipal principal,
                             @Valid @RequestBody FaqRequest request) {
        return faqService.create(principal, request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('INSTRUCTOR', 'ADMIN')")
    public FaqManaged update(@AuthenticationPrincipal AuthPrincipal principal,
                             @PathVariable Long id,
                             @Valid @RequestBody FaqRequest request) {
        return faqService.update(principal, id, request);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('INSTRUCTOR', 'ADMIN')")
    public FaqManaged updateStatus(@AuthenticationPrincipal AuthPrincipal principal,
                                   @PathVariable Long id,
                                   @Valid @RequestBody FaqStatusRequest request) {
        return faqService.updateStatus(principal, id, request.status());
    }
}
