package com.hejingbo.library.dto;

import jakarta.validation.constraints.NotBlank;

public record BorrowRequest(@NotBlank(message = "请选择图书") String bookId) {
}
