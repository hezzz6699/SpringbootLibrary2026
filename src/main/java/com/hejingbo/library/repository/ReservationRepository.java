package com.hejingbo.library.repository;

import com.hejingbo.library.entity.Reservation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface ReservationRepository extends JpaRepository<Reservation, String>, JpaSpecificationExecutor<Reservation> {

    boolean existsByUserIdAndBookIdAndStatusIn(String userId, String bookId, List<String> statuses);

    boolean existsByBookIdAndStatusIn(String bookId, List<String> statuses);

    Optional<Reservation> findFirstByUserIdAndBookIdAndStatusOrderByReserveTimeAsc(String userId, String bookId, String status);

    Optional<Reservation> findFirstByBookIdAndStatusOrderByReserveTimeAsc(String bookId, String status);

    List<Reservation> findByStatusAndExpireTimeBefore(String status, LocalDateTime time);

    long countByStatus(String status);

    long countByStatusIn(List<String> statuses);

    long countByBookIdAndStatus(String bookId, String status);

    long countByBookIdAndStatusAndReserveTimeBefore(String bookId, String status, LocalDateTime time);

    long countByUserIdAndStatusIn(String userId, List<String> statuses);

    boolean existsByUserId(String userId);

    boolean existsByBookId(String bookId);
}
