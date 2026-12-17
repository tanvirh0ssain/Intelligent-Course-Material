package com.courseqa.dto;

import com.courseqa.domain.FaqStatus;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public final class FaqDtos {

    private FaqDtos() {
    }

    public record FaqPublic(
            Long id,
            String question,
            String answer,
            Long categoryId,
            String categoryName,
            int priority
    ) {
    }

    public record FaqManaged(
            Long id,
            String question,
            String answer,
            Long categoryId,
            String categoryName,
            int priority,
            String status,
            Long createdBy,
            String createdByName,
            LocalDateTime createdAt,
            LocalDateTime updatedAt
    ) {
    }

    public record FaqRequest(
            @NotBlank(message = "Question is required")
            @Size(max = 500, message = "Question must be at most 500 characters")
            String question,
            @NotBlank(message = "Answer is required")
            @Size(max = 5000, message = "Answer must be at most 5000 characters")
            String answer,
            Long categoryId,
            @Min(value = -100000, message = "Priority is too small")
            @Max(value = 100000, message = "Priority is too large")
            Integer priority
    ) {
    }

    public record FaqStatusRequest(@NotNull(message = "status is required") FaqStatus status) {
    }
}
