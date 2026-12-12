package com.hejingbo.library.dto;

import com.hejingbo.library.entity.BookCopy;

public record BookCopyView(
        String id,
        String copyCode,
        boolean borrowed,
        boolean reserved,
        String reservedForName
) {

    public static BookCopyView from(BookCopy copy) {
        boolean reserved = copy.getReservedFor() != null;
        return new BookCopyView(
                copy.getId(),
                copy.getCopyCode(),
                copy.isBorrowed(),
                reserved,
                reserved ? copy.getReservedFor().getName() : null
        );
    }
}
