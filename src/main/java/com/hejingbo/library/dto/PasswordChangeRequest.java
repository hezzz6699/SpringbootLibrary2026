package com.hejingbo.library.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PasswordChangeRequest(
        @NotBlank(message = "请输入原密码") String oldPassword,
        @NotBlank(message = "请输入新密码") @Size(min = 6, max = 32, message = "新密码长度为 6-32 位") String newPassword
) {
}
