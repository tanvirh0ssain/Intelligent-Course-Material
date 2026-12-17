package com.courseqa.auth;

import com.courseqa.common.ApiException;
import com.courseqa.domain.UserStatus;
import com.courseqa.dto.AuthDtos.LoginRequest;
import com.courseqa.dto.AuthDtos.LoginResponse;
import com.courseqa.dto.UserDtos.UserResponse;
import com.courseqa.security.JwtService;
import com.courseqa.user.User;
import com.courseqa.user.UserMapper;
import com.courseqa.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {
        String username = request.username().trim();
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS",
                        "Invalid username or password."));

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS",
                    "Invalid username or password.");
        }
        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new ApiException(HttpStatus.FORBIDDEN, "ACCOUNT_DISABLED",
                    "This account has been disabled. Contact an administrator.");
        }

        JwtService.TokenIssue token = jwtService.issue(user);
        return new LoginResponse(token.token(), token.expiresAt(), UserMapper.toResponse(user));
    }

    @Transactional(readOnly = true)
    public UserResponse me(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "User no longer exists."));
        return UserMapper.toResponse(user);
    }
}
