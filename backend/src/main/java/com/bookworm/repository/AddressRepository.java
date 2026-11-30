package com.bookworm.repository;

import com.bookworm.domain.Address;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AddressRepository extends JpaRepository<Address, Long> {
    List<Address> findByMemberIdOrderByIdAsc(Long memberId);

    Optional<Address> findByIdAndMemberId(Long id, Long memberId);
}
