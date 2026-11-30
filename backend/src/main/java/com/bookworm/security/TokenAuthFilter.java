package com.bookworm.security;

import com.bookworm.domain.Member;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Resolves the bearer token to a member and stores it on the request. It never rejects a request itself:
 * authorization is enforced per endpoint by {@link CurrentMemberResolver}, so public endpoints stay public.
 */
@Component
public class TokenAuthFilter extends OncePerRequestFilter {

    public static final String MEMBER_ATTRIBUTE = "bookworm.member";
    public static final String TOKEN_ATTRIBUTE = "bookworm.token";
    private static final String PREFIX = "Bearer ";
    private static final int MAX_TOKEN_LENGTH = 200;

    private final TokenService tokenService;

    public TokenAuthFilter(TokenService tokenService) {
        this.tokenService = tokenService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith(PREFIX)) {
            String token = header.substring(PREFIX.length()).trim();
            if (!token.isEmpty() && token.length() <= MAX_TOKEN_LENGTH) {
                Member member = tokenService.resolve(token).orElse(null);
                if (member != null) {
                    request.setAttribute(MEMBER_ATTRIBUTE, member);
                    request.setAttribute(TOKEN_ATTRIBUTE, token);
                }
            }
        }
        chain.doFilter(request, response);
    }
}
