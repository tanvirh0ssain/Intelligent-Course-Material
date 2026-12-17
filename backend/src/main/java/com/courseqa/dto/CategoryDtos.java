package com.courseqa.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public final class CategoryDtos {

    private CategoryDtos() {
    }

    public record CategoryResponse(
            Long id,
            String name,
            String code,
            String description,
            boolean active,
            long documentCount,
            long faqCount,
            LocalDateTime createdAt,
            LocalDateTime updatedAt
    ) {
    }

    public record CategoryRequest(
            @NotBlank(message = "Category name is required")
            @Size(max = 100, message = "Category name must be at most 100 characters")
            String name,
            @NotBlank(message = "Category code is required")
            @Pattern(regexp = "[A-Za-z0-9_-]{2,30}", message = "Code must be 2-30 letters, digits, underscore or hyphen")
            String code,
            @Size(max = 500, message = "Description must be at most 500 characters")
            String description
    ) {
    }

    public record CategoryStatusRequest(@NotNull(message = "active is required") Boolean active) {
    }
}
