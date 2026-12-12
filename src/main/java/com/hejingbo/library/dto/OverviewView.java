package com.hejingbo.library.dto;

public record OverviewView(
        long totalBooks,
        long totalCopies,
        long totalUsers,
        long activeLoans,
        long overdueLoans,
        long activeReservations,
        long todayBorrows,
        long discardedBooks
) {
}
