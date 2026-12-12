package com.hejingbo.library.dto;

import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
        @NotBlank(message = "请输入手机号") String phone,
        @NotBlank(message = "请输入密码") String password
) {
}
