package com.hejingbo.library.dto;

import com.hejingbo.library.entity.Book;

import java.time.LocalDateTime;
import java.util.List;

public record BookView(
        String id,
        String title,
        String author,
        String type,
        String publisher,
        Integer days,
        Double price,
        Integer stock,
        Integer totalCopies,
        String status,
        String introduction,
        String coverUrl,
        LocalDateTime createTime,
        List<BookCopyView> copies,
        List<AttachmentView> attachments
) {

    public static BookView from(Book book, boolean detail) {
        List<BookCopyView> copies = detail
                ? book.getBookCopies().stream().map(BookCopyView::from).toList()
                : List.of();
        List<AttachmentView> attachments = detail
                ? book.getAttachments().stream().map(AttachmentView::from).toList()
                : List.of();

        return new BookView(
                book.getId(),
                book.getTitle(),
                book.getAuthor(),
                book.getType(),
                book.getPublisher(),
                book.getDays(),
                book.getPrice(),
                book.getStock(),
                book.getTotalCopies(),
                book.getStatus(),
                book.getIntroduction(),
                book.getCoverUrl(),
                book.getCreateTime(),
                copies,
                attachments
        );
    }
}
