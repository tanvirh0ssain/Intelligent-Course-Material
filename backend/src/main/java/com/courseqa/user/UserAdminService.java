package com.courseqa.user;

import com.courseqa.common.ApiException;
import com.courseqa.common.LikeUtils;
import com.courseqa.common.PageResponse;
import com.courseqa.common.PageUtils;
import com.courseqa.domain.UserRole;
import com.courseqa.domain.UserStatus;
import com.courseqa.dto.UserDtos.UserResponse;
import com.courseqa.security.AuthPrincipal;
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
public class UserAdminService {

    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public PageResponse<UserResponse> list(UserRole role, UserStatus status, String keyword, int page, int size) {
        Pageable pageable = PageUtils.pageable(page, size, Sort.by("username").ascending());
        Specification<User> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (role != null) {
                predicates.add(cb.equal(root.get("role"), role));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (keyword != null && !keyword.isBlank()) {
                String pattern = LikeUtils.containsPattern(keyword.trim());
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("username")), pattern, LikeUtils.ESCAPE_CHAR),
                        cb.like(cb.lower(root.get("fullName")), pattern, LikeUtils.ESCAPE_CHAR),
                        cb.like(cb.lower(root.get("email")), pattern, LikeUtils.ESCAPE_CHAR)
                ));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
        Page<User> result = userRepository.findAll(spec, pageable);
        return PageResponse.of(result.getContent().stream().map(UserMapper::toResponse).toList(), result);
    }

    @Transactional
    public UserResponse updateRole(AuthPrincipal principal, Long targetId, UserRole newRole) {
        User target = find(targetId);
        if (target.getId().equals(principal.id()) && target.getRole() != newRole) {
            throw new ApiException(HttpStatus.CONFLICT, "SELF_ROLE_CHANGE",
                    "You cannot change your own role.");
        }
        if (target.getRole() == UserRole.ADMIN && target.getStatus() == UserStatus.ACTIVE
                && newRole != UserRole.ADMIN && isLastActiveAdmin()) {
            throw new ApiException(HttpStatus.CONFLICT, "LAST_ADMIN_REQUIRED",
                    "At least one active administrator must remain.");
        }
        target.setRole(newRole);
        return UserMapper.toResponse(userRepository.save(target));
    }

    @Transactional
    public UserResponse updateStatus(AuthPrincipal principal, Long targetId, UserStatus newStatus) {
        User target = find(targetId);
        if (target.getId().equals(principal.id()) && newStatus == UserStatus.DISABLED) {
            throw new ApiException(HttpStatus.CONFLICT, "SELF_DISABLE",
                    "You cannot disable your own account.");
        }
        if (target.getRole() == UserRole.ADMIN && target.getStatus() == UserStatus.ACTIVE
                && newStatus == UserStatus.DISABLED && isLastActiveAdmin()) {
            throw new ApiException(HttpStatus.CONFLICT, "LAST_ADMIN_REQUIRED",
                    "At least one active administrator must remain.");
        }
        target.setStatus(newStatus);
        return UserMapper.toResponse(userRepository.save(target));
    }

    private boolean isLastActiveAdmin() {
        return userRepository.countByRoleAndStatus(UserRole.ADMIN, UserStatus.ACTIVE) <= 1;
    }

    private User find(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "User not found."));
    }
}
