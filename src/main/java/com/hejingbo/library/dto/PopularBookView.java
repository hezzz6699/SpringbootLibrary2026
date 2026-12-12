package com.hejingbo.library.dto;

public record PopularBookView(
        String bookId,
        String title,
        String author,
        String coverUrl,
        long borrowCount
) {
}
