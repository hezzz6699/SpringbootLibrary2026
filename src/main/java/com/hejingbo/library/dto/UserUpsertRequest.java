package com.hejingbo.library.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record UserUpsertRequest(
        @NotBlank(message = "请输入姓名") @Size(max = 50, message = "姓名过长") String name,
        @NotBlank(message = "请输入手机号")
        @Pattern(regexp = "^1[3-9]\\d{9}$", message = "请输入 11 位手机号") String phone,
        @Size(min = 6, max = 32, message = "密码长度为 6-32 位") String password,
        @NotBlank(message = "请选择角色") String role,
        String major,
        String grade,
        String college,
        String title,
        String area,
        String duty,
        Integer permissionLevel,
        LocalDate entryTime,
        Boolean enabled
) {
}
