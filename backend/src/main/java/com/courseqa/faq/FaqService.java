package com.courseqa.faq;

import com.courseqa.category.CourseCategory;
import com.courseqa.category.CourseCategoryRepository;
import com.courseqa.common.ApiException;
import com.courseqa.common.LikeUtils;
import com.courseqa.common.PageResponse;
import com.courseqa.common.PageUtils;
import com.courseqa.domain.FaqStatus;
import com.courseqa.dto.FaqDtos.FaqManaged;
import com.courseqa.dto.FaqDtos.FaqPublic;
import com.courseqa.dto.FaqDtos.FaqRequest;
import com.courseqa.security.AuthPrincipal;
import com.courseqa.user.User;
import com.courseqa.user.UserRepository;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class FaqService {

    private final FaqRepository faqRepository;
    private final CourseCategoryRepository categoryRepository;
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public PageResponse<FaqPublic> listPublic(Long categoryId, String keyword, int page, int size) {
        Pageable pageable = PageUtils.pageable(page, size,
                Sort.by(Sort.Order.desc("priority"), Sort.Order.desc("updatedAt"), Sort.Order.desc("id")));
        Specification<Faq> spec = (root, query, cb) -> {
            Join<Faq, CourseCategory> category = root.join("category", JoinType.LEFT);
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("status"), FaqStatus.ACTIVE));
            if (categoryId != null) {
                predicates.add(cb.or(cb.equal(category.get("id"), categoryId), cb.isNull(category)));
            }
            if (keyword != null && !keyword.isBlank()) {
                String pattern = LikeUtils.containsPattern(keyword.trim());
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("question")), pattern, LikeUtils.ESCAPE_CHAR),
                        cb.like(cb.lower(root.get("answer")), pattern, LikeUtils.ESCAPE_CHAR)
                ));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
        Page<Faq> result = faqRepository.findAll(spec, pageable);
        return PageResponse.of(result.getContent().stream().map(this::toPublic).toList(), result);
    }

    @Transactional(readOnly = true)
    public PageResponse<FaqManaged> listManage(AuthPrincipal principal, Long categoryId, FaqStatus status,
                                                String keyword, int page, int size) {
        Pageable pageable = PageUtils.pageable(page, size,
                Sort.by(Sort.Order.desc("priority"), Sort.Order.desc("updatedAt"), Sort.Order.desc("id")));
        Specification<Faq> spec = (root, query, cb) -> {
            Join<Faq, CourseCategory> category = root.join("category", JoinType.LEFT);
            List<Predicate> predicates = new ArrayList<>();
            if (!principal.isAdmin()) {
                predicates.add(cb.equal(root.get("createdBy").get("id"), principal.id()));
            }
            if (categoryId != null) {
                predicates.add(cb.equal(category.get("id"), categoryId));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (keyword != null && !keyword.isBlank()) {
                String pattern = LikeUtils.containsPattern(keyword.trim());
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("question")), pattern, LikeUtils.ESCAPE_CHAR),
                        cb.like(cb.lower(root.get("answer")), pattern, LikeUtils.ESCAPE_CHAR)
                ));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
        Page<Faq> result = faqRepository.findAll(spec, pageable);
        return PageResponse.of(result.getContent().stream().map(this::toManaged).toList(), result);
    }

    @Transactional
    public FaqManaged create(AuthPrincipal principal, FaqRequest request) {
        Faq faq = new Faq();
        faq.setQuestion(cleanRequired(request.question(), "Question", 500));
        faq.setAnswer(cleanRequired(request.answer(), "Answer", 5000));
        faq.setPriority(request.priority() == null ? 0 : request.priority());
        faq.setCategory(resolveCategory(request.categoryId(), null));
        faq.setCreatedBy(userRepository.findById(principal.id())
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "User no longer exists.")));
        faq.setStatus(FaqStatus.ACTIVE);
        return toManaged(faqRepository.save(faq));
    }

    @Transactional
    public FaqManaged update(AuthPrincipal principal, Long id, FaqRequest request) {
        Faq faq = find(id);
        ensureCanManage(principal, faq);
        faq.setQuestion(cleanRequired(request.question(), "Question", 500));
        faq.setAnswer(cleanRequired(request.answer(), "Answer", 5000));
        faq.setPriority(request.priority() == null ? 0 : request.priority());
        Long existingCategoryId = faq.getCategory() == null ? null : faq.getCategory().getId();
        faq.setCategory(resolveCategory(request.categoryId(), existingCategoryId));
        return toManaged(faqRepository.save(faq));
    }

    @Transactional
    public FaqManaged updateStatus(AuthPrincipal principal, Long id, FaqStatus newStatus) {
        Faq faq = find(id);
        ensureCanManage(principal, faq);
        faq.setStatus(newStatus);
        return toManaged(faqRepository.save(faq));
    }

    private CourseCategory resolveCategory(Long categoryId, Long existingCategoryId) {
        if (categoryId == null) {
            return null;
        }
        CourseCategory category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Course category not found."));
        boolean sameAsExisting = existingCategoryId != null && existingCategoryId.equals(categoryId);
        if (!category.isActive() && !sameAsExisting) {
            throw new ApiException(HttpStatus.CONFLICT, "CATEGORY_INACTIVE",
                    "This category is inactive and cannot be assigned to an FAQ.");
        }
        return category;
    }

    private String cleanRequired(String value, String field, int max) {
        String trimmed = value == null ? "" : value.trim();
        if (trimmed.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", field + " is required.");
        }
        if (trimmed.length() > max) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR",
                    field + " must be at most " + max + " characters.");
        }
        return trimmed;
    }

    private Faq find(Long id) {
        return faqRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "FAQ not found."));
    }

    private void ensureCanManage(AuthPrincipal principal, Faq faq) {
        if (!principal.isAdmin() && !faq.getCreatedBy().getId().equals(principal.id())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN",
                    "You can only manage FAQs that you created.");
        }
    }

    private FaqPublic toPublic(Faq faq) {
        return new FaqPublic(
                faq.getId(),
                faq.getQuestion(),
                faq.getAnswer(),
                faq.getCategory() == null ? null : faq.getCategory().getId(),
                faq.getCategory() == null ? "General" : faq.getCategory().getName(),
                faq.getPriority()
        );
    }

    private FaqManaged toManaged(Faq faq) {
        return new FaqManaged(
                faq.getId(),
                faq.getQuestion(),
                faq.getAnswer(),
                faq.getCategory() == null ? null : faq.getCategory().getId(),
                faq.getCategory() == null ? "General" : faq.getCategory().getName(),
                faq.getPriority(),
                faq.getStatus().name(),
                faq.getCreatedBy().getId(),
                faq.getCreatedBy().getFullName(),
                faq.getCreatedAt(),
                faq.getUpdatedAt()
        );
    }
}
