package com.bookworm.repository;

import com.bookworm.domain.Order;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrderRepository extends JpaRepository<Order, Long> {
    List<Order> findByMemberIdOrderByCreatedAtDesc(Long memberId);

    Optional<Order> findByIdAndMemberId(Long id, Long memberId);

    /**
     * Row lock for every order state change (pay, cancel, return, modify). Concurrent requests for the same order
     * run one after the other, and the status is re-checked after the lock is taken.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from PurchaseOrder o where o.id = :id and o.member.id = :memberId")
    Optional<Order> findByIdAndMemberIdForUpdate(@Param("id") Long id, @Param("memberId") Long memberId);
}
