package com.courseqa.category;

import com.courseqa.common.ApiException;
import com.courseqa.document.DocumentRepository;
import com.courseqa.dto.CategoryDtos.CategoryRequest;
import com.courseqa.dto.CategoryDtos.CategoryResponse;
import com.courseqa.faq.FaqRepository;
import com.courseqa.security.AuthPrincipal;
import com.courseqa.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class CategoryService {

    private final CourseCategoryRepository categoryRepository;
    private final DocumentRepository documentRepository;
    private final FaqRepository faqRepository;
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public List<CategoryResponse> list(AuthPrincipal principal, boolean includeInactive) {
        if (includeInactive && !principal.isAdmin()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN",
                    "Only administrators can view inactive categories.");
        }
        List<CourseCategory> categories = includeInactive
                ? categoryRepository.findAllByOrderByNameAsc()
                : categoryRepository.findByActiveTrueOrderByNameAsc();
        return categories.stream().map(this::toResponse).toList();
    }

    @Transactional
    public CategoryResponse create(AuthPrincipal principal, CategoryRequest request) {
        String name = request.name().trim();
        String code = request.code().trim().toUpperCase(Locale.ROOT);
        ensureUnique(name, code, null);

        CourseCategory category = new CourseCategory();
        category.setName(name);
        category.setCode(code);
        category.setDescription(normalizeOptional(request.description()));
        category.setActive(true);
        category.setCreatedBy(userRepository.findById(principal.id())
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "User no longer exists.")));
        return toResponse(categoryRepository.save(category));
    }

    @Transactional
    public CategoryResponse update(Long id, CategoryRequest request) {
        CourseCategory category = find(id);
        String name = request.name().trim();
        String code = request.code().trim().toUpperCase(Locale.ROOT);
        ensureUnique(name, code, id);
        category.setName(name);
        category.setCode(code);
        category.setDescription(normalizeOptional(request.description()));
        return toResponse(categoryRepository.save(category));
    }

    @Transactional
    public CategoryResponse updateStatus(Long id, boolean active) {
        CourseCategory category = find(id);
        category.setActive(active);
        return toResponse(categoryRepository.save(category));
    }

    @Transactional
    public void delete(Long id) {
        CourseCategory category = find(id);
        long docs = documentRepository.countByCategoryId(id);
        long faqs = faqRepository.countByCategoryId(id);
        if (docs > 0 || faqs > 0) {
            throw new ApiException(HttpStatus.CONFLICT, "CATEGORY_IN_USE",
                    "This category is referenced by documents or FAQs. Deactivate it instead of deleting.",
                    java.util.Map.of("documentCount", docs, "faqCount", faqs));
        }
        categoryRepository.delete(category);
    }

    private CourseCategory find(Long id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Course category not found."));
    }

    private void ensureUnique(String name, String code, Long excludeId) {
        categoryRepository.findByNameIgnoreCase(name).ifPresent(existing -> {
            if (excludeId == null || !existing.getId().equals(excludeId)) {
                throw new ApiException(HttpStatus.CONFLICT, "DUPLICATE_CATEGORY",
                        "A category with this name already exists.");
            }
        });
        categoryRepository.findByCodeIgnoreCase(code).ifPresent(existing -> {
            if (excludeId == null || !existing.getId().equals(excludeId)) {
                throw new ApiException(HttpStatus.CONFLICT, "DUPLICATE_CATEGORY",
                        "A category with this code already exists.");
            }
        });
    }

    private CategoryResponse toResponse(CourseCategory category) {
        return new CategoryResponse(
                category.getId(),
                category.getName(),
                category.getCode(),
                category.getDescription(),
                category.isActive(),
                documentRepository.countByCategoryId(category.getId()),
                faqRepository.countByCategoryId(category.getId()),
                category.getCreatedAt(),
                category.getUpdatedAt()
        );
    }

    private String normalizeOptional(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
