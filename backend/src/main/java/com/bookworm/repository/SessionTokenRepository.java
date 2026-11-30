package com.bookworm.repository;

import com.bookworm.domain.SessionToken;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SessionTokenRepository extends JpaRepository<SessionToken, Long> {
    Optional<SessionToken> findByTokenHash(String tokenHash);

    void deleteByTokenHash(String tokenHash);
}
