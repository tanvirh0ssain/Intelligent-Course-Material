package com.courseqa.document;

import com.courseqa.common.PageResponse;
import com.courseqa.domain.DocumentStatus;
import com.courseqa.domain.FileType;
import com.courseqa.dto.DocumentDtos.DocumentSummary;
import com.courseqa.security.AuthPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/api/documents")
@PreAuthorize("hasAnyRole('STUDENT', 'INSTRUCTOR', 'ADMIN')")
@RequiredArgsConstructor
public class DocumentController {

    private final DocumentService documentService;

    @GetMapping
    public PageResponse<DocumentSummary> list(
            @AuthenticationPrincipal AuthPrincipal principal,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) DocumentStatus status,
            @RequestParam(required = false) FileType fileType,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String tag,
            @RequestParam(defaultValue = "false") boolean mine,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return documentService.list(principal, categoryId, status, fileType, keyword, tag, mine, page, size);
    }

    @GetMapping("/{id}")
    public DocumentSummary get(@AuthenticationPrincipal AuthPrincipal principal, @PathVariable Long id) {
        return documentService.get(principal, id);
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public DocumentSummary upload(
            @AuthenticationPrincipal AuthPrincipal principal,
            @RequestParam String title,
            @RequestParam Long categoryId,
            @RequestParam(required = false) String description,
            @RequestParam(required = false) String tags,
            @RequestPart("file") MultipartFile file) {
        return documentService.upload(principal, title, categoryId, description, tags, file);
    }

    @GetMapping("/{id}/file")
    public ResponseEntity<Resource> download(@AuthenticationPrincipal AuthPrincipal principal, @PathVariable Long id) {
        DocumentService.DocumentFile file = documentService.getFile(principal, id);
        Resource resource = new FileSystemResource(file.path());
        ContentDisposition disposition = ContentDisposition.attachment()
                .filename(file.originalFilename(), StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(file.fileType().contentType()))
                .contentLength(file.fileSize())
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .body(resource);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal AuthPrincipal principal, @PathVariable Long id) {
        documentService.delete(principal, id);
    }
}
