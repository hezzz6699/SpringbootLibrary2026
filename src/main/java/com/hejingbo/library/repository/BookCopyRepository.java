package com.hejingbo.library.repository;

import com.hejingbo.library.entity.BookCopy;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BookCopyRepository extends JpaRepository<BookCopy, String> {

    Optional<BookCopy> findFirstByBookIdAndBorrowedFalseAndReservedForIsNullOrderByCreateTimeAsc(String bookId);

    Optional<BookCopy> findFirstByBookIdAndReservedForId(String bookId, String userId);

    Optional<BookCopy> findFirstByReservedForId(String userId);

    List<BookCopy> findByBookIdOrderByCreateTimeAsc(String bookId);

    long countByBookId(String bookId);

    long countByBookIdAndBorrowedTrue(String bookId);
}
