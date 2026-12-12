package com.hejingbo.library.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ProfileUpdateRequest(
        @NotBlank(message = "请输入姓名") @Size(max = 50, message = "姓名过长") String name,
        @NotBlank(message = "请输入手机号")
        @Pattern(regexp = "^1[3-9]\\d{9}$", message = "请输入 11 位手机号") String phone,
        String major,
        String grade,
        String college,
        String title,
        String area,
        String duty
) {
}
