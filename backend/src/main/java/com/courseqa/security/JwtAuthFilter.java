package com.courseqa.security;

import com.courseqa.common.ApiError;
import com.courseqa.domain.UserStatus;
import com.courseqa.user.User;
import com.courseqa.user.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@Component
@RequiredArgsConstructor
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final UserRepository userRepository;
    private final ObjectMapper objectMapper;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        String token = header.substring(7).trim();
        try {
            Claims claims = jwtService.parse(token);
            Number uidClaim = claims.get("uid", Number.class);
            if (uidClaim == null) {
                writeError(response, request, HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Invalid authentication token.");
                return;
            }
            User user = userRepository.findById(uidClaim.longValue()).orElse(null);
            if (user == null) {
                writeError(response, request, HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "The account for this token no longer exists.");
                return;
            }
            if (user.getStatus() != UserStatus.ACTIVE) {
                writeError(response, request, HttpStatus.FORBIDDEN, "ACCOUNT_DISABLED", "This account has been disabled.");
                return;
            }

            AuthPrincipal principal = new AuthPrincipal(user.getId(), user.getUsername(), user.getRole().name());
            UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                    principal, null, List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole().name())));
            SecurityContextHolder.getContext().setAuthentication(authentication);
            filterChain.doFilter(request, response);
        } catch (JwtException | IllegalArgumentException ex) {
            SecurityContextHolder.clearContext();
            writeError(response, request, HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Authentication token is invalid or expired.");
        }
    }

    private void writeError(HttpServletResponse response, HttpServletRequest request,
                            HttpStatus status, String code, String message) throws IOException {
        response.setStatus(status.value());
        response.setContentType("application/json;charset=UTF-8");
        objectMapper.writeValue(response.getWriter(), ApiError.of(status, code, message, request.getRequestURI()));
    }
}
