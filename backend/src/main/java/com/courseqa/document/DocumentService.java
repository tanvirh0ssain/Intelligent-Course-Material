package com.courseqa.document;

import com.courseqa.category.CourseCategory;
import com.courseqa.category.CourseCategoryRepository;
import com.courseqa.common.ApiException;
import com.courseqa.common.LikeUtils;
import com.courseqa.common.PageResponse;
import com.courseqa.common.PageUtils;
import com.courseqa.config.AppProperties;
import com.courseqa.domain.DocumentStatus;
import com.courseqa.domain.FileType;
import com.courseqa.document.ChunkingService.ChunkingResult;
import com.courseqa.document.LocalFileStorage.StoredFile;
import com.courseqa.document.parser.ParserRegistry;
import com.courseqa.dto.DocumentDtos.DocumentSummary;
import com.courseqa.security.AuthPrincipal;
import com.courseqa.user.User;
import com.courseqa.user.UserRepository;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class DocumentService {

    private final DocumentRepository documentRepository;
    private final DocumentChunkRepository chunkRepository;
    private final CourseCategoryRepository categoryRepository;
    private final UserRepository userRepository;
    private final LocalFileStorage storage;
    private final ParserRegistry parserRegistry;
    private final ChunkingService chunkingService;
    private final DocumentIngestionTxService ingestionTxService;
    private final AppProperties properties;

    @Transactional(readOnly = true)
    public PageResponse<DocumentSummary> list(AuthPrincipal principal, Long categoryId, DocumentStatus status,
                                               FileType fileType, String keyword, String tag, boolean mine,
                                               int page, int size) {
        Pageable pageable = PageUtils.pageable(page, size,
                Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id")));
        Specification<Document> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (mine || !principal.isAdmin()) {
                predicates.add(cb.equal(root.get("uploadedBy").get("id"), principal.id()));
            }
            if (categoryId != null) {
                predicates.add(cb.equal(root.get("category").get("id"), categoryId));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (fileType != null) {
                predicates.add(cb.equal(root.get("fileType"), fileType));
            }
            if (keyword != null && !keyword.isBlank()) {
                String pattern = LikeUtils.containsPattern(keyword.trim());
                predicates.add(cb.like(cb.lower(root.get("title")), pattern, LikeUtils.ESCAPE_CHAR));
            }
            if (tag != null && !tag.isBlank()) {
                String pattern = LikeUtils.containsPattern(tag.trim());
                predicates.add(cb.like(cb.lower(root.get("tags")), pattern, LikeUtils.ESCAPE_CHAR));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
        Page<Document> result = documentRepository.findAll(spec, pageable);
        return PageResponse.of(result.getContent().stream().map(this::toSummary).toList(), result);
    }

    @Transactional(readOnly = true)
    public DocumentSummary get(AuthPrincipal principal, Long id) {
        Document document = find(id);
        ensureCanView(principal, document);
        return toSummary(document);
    }

    @Transactional
    public DocumentFile getFile(AuthPrincipal principal, Long id) {
        Document document = find(id);
        ensureCanView(principal, document);
        Path path = storage.resolveExisting(document.getFilePath());
        documentRepository.incrementDownloadCount(id);
        return new DocumentFile(path, document.getOriginalFilename(), document.getFileType(), document.getFileSize());
    }

    public DocumentSummary upload(AuthPrincipal principal, String title, Long categoryId,
                                  String description, String tags, MultipartFile file) {
        String cleanTitle = title == null ? "" : title.trim();
        if (cleanTitle.isEmpty() || cleanTitle.length() > 200) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR",
                    "Title is required and must be at most 200 characters.");
        }
        String cleanDescription = normalizeOptional(description);
        if (cleanDescription != null && cleanDescription.length() > 1000) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR",
                    "Description must be at most 1000 characters.");
        }
        String cleanTags = normalizeTags(tags);
        if (cleanTags != null && cleanTags.length() > 255) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR",
                    "Tags must be at most 255 characters after normalization.");
        }
        if (categoryId == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Category is required.");
        }
        CourseCategory category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Course category not found."));
        if (!category.isActive()) {
            throw new ApiException(HttpStatus.CONFLICT, "CATEGORY_INACTIVE",
                    "This category is inactive and cannot receive new documents.");
        }
        if (file == null || file.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "FILE_EMPTY", "The uploaded file is empty.");
        }

        long maxBytes = properties.getStorage().getMaxUploadMb() * 1024L * 1024L;
        if (file.getSize() > maxBytes) {
            throw new ApiException(HttpStatus.PAYLOAD_TOO_LARGE, "FILE_TOO_LARGE",
                    "The uploaded file exceeds the " + properties.getStorage().getMaxUploadMb() + " MB limit.");
        }

        String originalFilename = sanitizeFilename(file.getOriginalFilename());
        if (originalFilename.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "UNSUPPORTED_FILE",
                    "A filename with a supported extension is required.");
        }
        if (originalFilename.length() > 255) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR",
                    "The filename must be at most 255 characters.");
        }
        FileType fileType = FileType.fromFilename(originalFilename)
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "UNSUPPORTED_FILE",
                        "Unsupported file format. Supported formats: PDF, DOCX, TXT, MD."));

        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_UPLOAD", "Could not read the uploaded file.");
        }
        if (bytes.length == 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "FILE_EMPTY", "The uploaded file is empty.");
        }
        if (bytes.length > maxBytes) {
            throw new ApiException(HttpStatus.PAYLOAD_TOO_LARGE, "FILE_TOO_LARGE",
                    "The uploaded file exceeds the " + properties.getStorage().getMaxUploadMb() + " MB limit.");
        }
        FileSignatureValidator.validate(fileType, bytes);

        String contentHash = sha256Hex(bytes);
        documentRepository.findByCategoryIdAndContentHash(categoryId, contentHash).ifPresent(existing -> {
            throw new ApiException(HttpStatus.CONFLICT, "DUPLICATE_DOCUMENT",
                    "A document with identical content already exists in this category.",
                    Map.of("existingDocumentId", existing.getId(),
                            "existingTitle", existing.getTitle(),
                            "existingCategoryId", categoryId));
        });

        User user = userRepository.findById(principal.id())
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "User no longer exists."));

        StoredFile storedFile = storage.store(bytes, fileType);

        Document document = new Document();
        document.setCategory(category);
        document.setUploadedBy(user);
        document.setTitle(cleanTitle);
        document.setDescription(cleanDescription);
        document.setTags(cleanTags);
        document.setOriginalFilename(originalFilename);
        document.setStoredFilename(storedFile.storedFilename());
        document.setFilePath(storedFile.relativePath());
        document.setFileType(fileType);
        document.setFileSize(bytes.length);
        document.setContentHash(contentHash);
        document.setStatus(DocumentStatus.PROCESSING);
        document.setChunkCount(0);
        document.setDownloadCount(0);
        try {
            document = documentRepository.saveAndFlush(document);
        } catch (DataIntegrityViolationException ex) {
            storage.deleteQuietly(storedFile.relativePath());
            throw new ApiException(HttpStatus.CONFLICT, "DUPLICATE_DOCUMENT",
                    "A document with identical content already exists in this category.");
        }

        try {
            List<TextSection> sections = parserRegistry.parse(fileType, bytes);
            ChunkingResult result = chunkingService.chunk(sections);
            if (result.chunks().isEmpty() || TextNormalizer.meaningfulLength(result.fullText()) < 10) {
                throw new DocumentProcessingException(
                        "No extractable text was found. Scanned PDFs require OCR, which is not supported; upload a text-based document.");
            }
            ingestionTxService.completeProcessing(document.getId(), result);
            document.setExtractedText(result.fullText());
            document.setChunkCount(result.chunks().size());
            document.setStatus(DocumentStatus.READY);
            document.setErrorMessage(null);
        } catch (Exception ex) {
            String message = friendlyError(ex);
            log.warn("Document processing failed for upload '{}': {}", cleanTitle, message);
            try {
                ingestionTxService.markFailed(document.getId(), message);
            } catch (Exception markEx) {
                log.error("Could not persist FAILED state for document {}", document.getId(), markEx);
                storage.deleteQuietly(storedFile.relativePath());
                throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "INGESTION_FAILED",
                        "The document could not be processed and its failure state could not be saved.");
            }
            storage.deleteQuietly(storedFile.relativePath());
            document.setExtractedText(null);
            document.setChunkCount(0);
            document.setStatus(DocumentStatus.FAILED);
            document.setErrorMessage(message);
        }
        return toSummary(document);
    }

    @Transactional
    public void delete(AuthPrincipal principal, Long id) {
        Document document = find(id);
        ensureCanMutate(principal, document);
        String filePath = document.getFilePath();
        chunkRepository.deleteByDocumentId(id);
        documentRepository.delete(document);
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    storage.deleteQuietly(filePath);
                }
            });
        } else {
            storage.deleteQuietly(filePath);
        }
    }

    private Document find(Long id) {
        return documentRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Document not found."));
    }

    private void ensureCanView(AuthPrincipal principal, Document document) {
        if (!principal.isAdmin()
                && !isOwner(principal, document)
                && document.getStatus() != DocumentStatus.READY) {
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN",
                    "You can only view documents you uploaded or READY documents available in search.");
        }
    }

    private void ensureCanMutate(AuthPrincipal principal, Document document) {
        if (!principal.isAdmin() && !isOwner(principal, document)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN",
                    "You can only manage documents that you uploaded.");
        }
    }

    private boolean isOwner(AuthPrincipal principal, Document document) {
        return document.getUploadedBy().getId().equals(principal.id());
    }

    private DocumentSummary toSummary(Document document) {
        return new DocumentSummary(
                document.getId(),
                document.getTitle(),
                document.getDescription(),
                document.getTags(),
                document.getCategory().getId(),
                document.getCategory().getName(),
                document.getOriginalFilename(),
                document.getFileType().name(),
                document.getFileSize(),
                document.getStatus().name(),
                document.getChunkCount(),
                document.getDownloadCount(),
                document.getErrorMessage(),
                document.getUploadedBy().getId(),
                document.getUploadedBy().getFullName(),
                document.getCreatedAt(),
                document.getUpdatedAt()
        );
    }

    private String sanitizeFilename(String raw) {
        if (raw == null) {
            return "";
        }
        String normalized = raw.replace('\\', '/');
        int slash = normalized.lastIndexOf('/');
        String name = slash >= 0 ? normalized.substring(slash + 1) : normalized;
        return name.replaceAll("[\\u0000-\\u001F]", "").trim();
    }

    private String normalizeOptional(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private String normalizeTags(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        LinkedHashSet<String> unique = new LinkedHashSet<>();
        for (String part : value.split(",")) {
            String tag = part.trim().toLowerCase(Locale.ROOT);
            if (!tag.isEmpty()) {
                unique.add(tag);
            }
        }
        if (unique.isEmpty()) {
            return null;
        }
        return String.join(",", unique);
    }

    private String friendlyError(Throwable ex) {
        String message;
        if (ex instanceof DocumentProcessingException) {
            message = ex.getMessage();
        } else {
            message = "Could not extract text from this document. The file may be corrupt or unsupported.";
        }
        if (message == null || message.isBlank()) {
            message = "Could not process this document.";
        }
        return message.length() <= 1000 ? message : message.substring(0, 1000);
    }

    private String sha256Hex(byte[] bytes) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(bytes));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 is not available", ex);
        }
    }

    public record DocumentFile(Path path, String originalFilename, FileType fileType, long fileSize) {
    }
}
