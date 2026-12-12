package com.hejingbo.library.dto;

import com.hejingbo.library.entity.Reservation;

import java.time.LocalDateTime;

public record ReservationView(
        String id,
        String bookId,
        String bookTitle,
        String author,
        String coverUrl,
        String userId,
        String userName,
        String userPhone,
        LocalDateTime reserveTime,
        LocalDateTime readyTime,
        LocalDateTime expireTime,
        String status,
        long queuePosition
) {

    public static ReservationView from(Reservation reservation, long queuePosition) {
        var book = reservation.getBook();
        return new ReservationView(
                reservation.getId(),
                book.getId(),
                book.getTitle(),
                book.getAuthor(),
                book.getCoverUrl(),
                reservation.getUser().getId(),
                reservation.getUser().getName(),
                reservation.getUser().getPhone(),
                reservation.getReserveTime(),
                reservation.getReadyTime(),
                reservation.getExpireTime(),
                reservation.getStatus(),
                queuePosition
        );
    }
}
