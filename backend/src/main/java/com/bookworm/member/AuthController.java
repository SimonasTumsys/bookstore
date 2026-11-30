package com.bookworm.member;

import com.bookworm.domain.Member;
import com.bookworm.dto.AuthDtos.LoginRequest;
import com.bookworm.dto.AuthDtos.LoginResponse;
import com.bookworm.security.CurrentMember;
import com.bookworm.security.TokenAuthFilter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
@Tag(name = "Member")
public class AuthController {

    private final AuthService auth;

    public AuthController(AuthService auth) {
        this.auth = auth;
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return auth.login(request);
    }

    @PostMapping("/guest")
    public LoginResponse guest() {
        return auth.startGuest();
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@CurrentMember(allowGuest = true) Member member, HttpServletRequest request) {
        auth.logout((String) request.getAttribute(TokenAuthFilter.TOKEN_ATTRIBUTE));
        return ResponseEntity.noContent().build();
    }
}
