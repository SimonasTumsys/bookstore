package com.bookworm.repository;

import com.bookworm.domain.CartItem;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CartItemRepository extends JpaRepository<CartItem, Long> {
    List<CartItem> findByMemberIdOrderByIdAsc(Long memberId);

    Optional<CartItem> findByMemberIdAndBookId(Long memberId, Long bookId);

    void deleteByMemberId(Long memberId);
}
