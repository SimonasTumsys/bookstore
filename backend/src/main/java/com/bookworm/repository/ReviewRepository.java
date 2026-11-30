package com.bookworm.repository;

import com.bookworm.domain.Review;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReviewRepository extends JpaRepository<Review, Long> {

    List<Review> findByBookIdOrderByCreatedAtDescIdDesc(Long bookId);

    /** Rows of [bookId, average stars, review count] for the given books. */
    @Query("select r.book.id, avg(r.stars), count(r) from Review r where r.book.id in :ids group by r.book.id")
    List<Object[]> ratingsFor(@Param("ids") Collection<Long> ids);
}
