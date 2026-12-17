package com.courseqa.dto;

import java.time.LocalDateTime;

public final class DocumentDtos {

    private DocumentDtos() {
    }

    public record DocumentSummary(
            Long id,
            String title,
            String description,
            String tags,
            Long categoryId,
            String categoryName,
            String originalFilename,
            String fileType,
            long fileSize,
            String status,
            int chunkCount,
            int downloadCount,
            String errorMessage,
            Long uploadedBy,
            String uploadedByName,
            LocalDateTime createdAt,
            LocalDateTime updatedAt
    ) {
    }
}
