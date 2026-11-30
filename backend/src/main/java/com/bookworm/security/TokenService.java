package com.bookworm.security;

import com.bookworm.domain.Member;
import com.bookworm.domain.SessionToken;
import com.bookworm.repository.SessionTokenRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Issues opaque random bearer tokens. Only the SHA-256 hash of a token is persisted. */
@Service
public class TokenService {

    public static final Duration TTL = Duration.ofHours(8);
    private static final int TOKEN_BYTES = 32;

    private final SessionTokenRepository tokens;
    private final Clock clock;
    private final SecureRandom random = new SecureRandom();

    public TokenService(SessionTokenRepository tokens, Clock clock) {
        this.tokens = tokens;
        this.clock = clock;
    }

    public record IssuedToken(String token, Instant expiresAt) {
    }

    @Transactional
    public IssuedToken issue(Member member) {
        byte[] bytes = new byte[TOKEN_BYTES];
        random.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        SessionToken session = new SessionToken();
        session.setTokenHash(hash(token));
        session.setMember(member);
        session.setExpiresAt(clock.instant().plus(TTL));
        tokens.save(session);
        return new IssuedToken(token, session.getExpiresAt());
    }

    @Transactional
    public Optional<Member> resolve(String token) {
        Optional<SessionToken> session = tokens.findByTokenHash(hash(token));
        if (session.isEmpty()) {
            return Optional.empty();
        }
        if (!session.get().getExpiresAt().isAfter(clock.instant())) {
            tokens.delete(session.get());
            return Optional.empty();
        }
        return Optional.of(session.get().getMember());
    }

    @Transactional
    public void revoke(String token) {
        tokens.deleteByTokenHash(hash(token));
    }

    static String hash(String token) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }
}
