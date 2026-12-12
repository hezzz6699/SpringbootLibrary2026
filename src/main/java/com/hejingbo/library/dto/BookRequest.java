package com.hejingbo.library.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record BookRequest(
        @NotBlank(message = "请输入书名") @Size(max = 200, message = "书名过长") String title,
        @NotBlank(message = "请输入作者") @Size(max = 100, message = "作者名过长") String author,
        @NotBlank(message = "请选择图书类型") @Size(max = 50, message = "类型过长") String type,
        @Size(max = 100, message = "出版社过长") String publisher,
        @NotNull(message = "请输入还书期限") @Min(value = 1, message = "期限至少 1 天")
        @Max(value = 365, message = "期限最多 365 天") Integer days,
        @DecimalMin(value = "0.0", message = "价格不能为负数") Double price,
        @NotNull(message = "请输入副本数量") @Min(value = 0, message = "副本数量不能为负数")
        @Max(value = 1000, message = "副本数量过大") Integer copyCount,
        @NotBlank(message = "请选择图书状态") String status,
        @Size(max = 5000, message = "简介过长") String introduction
) {
}
