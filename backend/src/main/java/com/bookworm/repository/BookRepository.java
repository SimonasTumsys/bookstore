package com.bookworm.repository;

import com.bookworm.domain.Book;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BookRepository extends JpaRepository<Book, Long>, JpaSpecificationExecutor<Book> {

    List<Book> findTop3ByBestsellerTrueOrderByCopiesSoldDesc();

    List<Book> findTop3ByOrderByPublishedOnDescIdDesc();

    List<Book> findByAuthorId(Long authorId);

    /** Atomic increment: two concurrent payments for the same book cannot lose an update. */
    @Modifying(flushAutomatically = true)
    @Query("update Book b set b.copiesSold = b.copiesSold + :n where b.id = :id")
    int addCopiesSold(@Param("id") Long id, @Param("n") int n);

    /** Atomic decrement that never goes below zero. */
    @Modifying(flushAutomatically = true)
    @Query("update Book b set b.copiesSold = b.copiesSold - :n where b.id = :id and b.copiesSold >= :n")
    int removeCopiesSold(@Param("id") Long id, @Param("n") int n);
}
