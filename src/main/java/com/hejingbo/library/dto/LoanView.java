package com.hejingbo.library.dto;

import com.hejingbo.library.entity.Loan;

import java.time.LocalDateTime;

public record LoanView(
        String id,
        String bookId,
        String bookTitle,
        String author,
        String coverUrl,
        String copyCode,
        String userId,
        String userName,
        String userPhone,
        LocalDateTime borrowDate,
        LocalDateTime dueDate,
        LocalDateTime returnDate,
        String status,
        boolean overdue
) {

    public static LoanView from(Loan loan) {
        var copy = loan.getBookCopy();
        var book = copy.getBook();
        boolean active = Loan.STATUS_BORROWED.equals(loan.getStatus())
                || Loan.STATUS_OVERDUE.equals(loan.getStatus());
        boolean overdue = Loan.STATUS_OVERDUE.equals(loan.getStatus())
                || (active && loan.getDueDate() != null && loan.getDueDate().isBefore(LocalDateTime.now()));

        return new LoanView(
                loan.getId(),
                book.getId(),
                book.getTitle(),
                book.getAuthor(),
                book.getCoverUrl(),
                copy.getCopyCode(),
                loan.getUser().getId(),
                loan.getUser().getName(),
                loan.getUser().getPhone(),
                loan.getBorrowDate(),
                loan.getDueDate(),
                loan.getReturnDate(),
                loan.getStatus(),
                overdue
        );
    }
}
