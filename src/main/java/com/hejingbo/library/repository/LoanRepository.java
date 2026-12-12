package com.hejingbo.library.repository;

import com.hejingbo.library.entity.Loan;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface LoanRepository extends JpaRepository<Loan, String>, JpaSpecificationExecutor<Loan> {

    long countByStatus(String status);

    long countByStatusIn(List<String> statuses);

    long countByBorrowDateBetween(LocalDateTime start, LocalDateTime end);

    long countByUserIdAndStatusIn(String userId, List<String> statuses);

    boolean existsByUserIdAndBookCopyBookIdAndStatusIn(String userId, String bookId, List<String> statuses);

    boolean existsByUserId(String userId);

    boolean existsByBookCopyBookIdAndStatusIn(String bookId, List<String> statuses);

    boolean existsByBookCopyBookId(String bookId);

    boolean existsByBookCopyId(String bookCopyId);

    List<Loan> findByStatusAndDueDateBefore(String status, LocalDateTime time);

    List<Loan> findByStatusInOrderByDueDateAsc(List<String> statuses);

    @Query("select l.bookCopy.book.id, count(l) from Loan l " +
            "group by l.bookCopy.book.id order by count(l) desc")
    List<Object[]> findPopularBooks(Pageable pageable);

    @Query("select l.borrowDate from Loan l where l.borrowDate >= :start")
    List<LocalDateTime> findBorrowDatesAfter(@Param("start") LocalDateTime start);
}
