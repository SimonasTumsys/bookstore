package com.bookworm.member;

import com.bookworm.domain.Member;
import com.bookworm.domain.MemberType;
import com.bookworm.domain.Role;
import com.bookworm.dto.AuthDtos.LoginRequest;
import com.bookworm.dto.AuthDtos.LoginResponse;
import com.bookworm.exception.ApiException;
import com.bookworm.repository.MemberRepository;
import com.bookworm.security.LoginAttemptService;
import com.bookworm.security.TokenService;
import com.bookworm.security.TokenService.IssuedToken;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);
    private static final String BAD_LOGIN = "Invalid email or password";

    private final MemberRepository members;
    private final PasswordEncoder encoder;
    private final TokenService tokens;
    private final LoginAttemptService attempts;
    private final MemberMapper mapper;
    /** Compared against when the email is unknown so response time does not reveal which emails exist. */
    private final String dummyHash;

    public AuthService(MemberRepository members, PasswordEncoder encoder, TokenService tokens,
            LoginAttemptService attempts, MemberMapper mapper) {
        this.members = members;
        this.encoder = encoder;
        this.tokens = tokens;
        this.attempts = attempts;
        this.mapper = mapper;
        this.dummyHash = encoder.encode("not-a-real-password");
    }

    @Transactional
    public LoginResponse login(LoginRequest request) {
        String email = request.email();
        if (attempts.isLocked(email)) {
            log.warn("event=login_blocked reason=too_many_attempts");
            throw ApiException.unauthorized(BAD_LOGIN);
        }
        Member member = members.findByEmailIgnoreCase(email).filter(m -> m.isRegistered() && m.getPasswordHash() != null)
                .orElse(null);
        String hash = member != null ? member.getPasswordHash() : dummyHash;
        boolean matches = encoder.matches(request.password(), hash);
        if (member == null || !matches) {
            attempts.recordFailure(email);
            log.warn("event=login_failed");
            throw ApiException.unauthorized(BAD_LOGIN);
        }
        attempts.clear(email);
        log.info("event=login_success memberId={}", member.getId());
        return respond(member);
    }

    @Transactional
    public LoginResponse startGuest() {
        Member guest = new Member();
        guest.setType(MemberType.GUEST);
        guest.setRole(Role.GUEST);
        guest.setFirstName("Guest");
        guest.setLastName("User");
        guest.setEntitlements("PUBLIC");
        members.save(guest);
        log.info("event=guest_session_started memberId={}", guest.getId());
        return respond(guest);
    }

    @Transactional
    public void logout(String token) {
        tokens.revoke(token);
    }

    private LoginResponse respond(Member member) {
        IssuedToken issued = tokens.issue(member);
        return new LoginResponse(issued.token(), issued.expiresAt(), mapper.toDto(member));
    }
}
