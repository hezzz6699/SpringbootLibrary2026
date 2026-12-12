package com.hejingbo.library.controller;

import com.hejingbo.library.common.ApiResponse;
import com.hejingbo.library.common.PageResult;
import com.hejingbo.library.dto.OperationLogView;
import com.hejingbo.library.security.AuthContext;
import com.hejingbo.library.service.OperationLogService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/logs")
@RequiredArgsConstructor
public class OperationLogController {

    private final OperationLogService operationLogService;

    @GetMapping
    public ApiResponse<PageResult<OperationLogView>> list(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Boolean success,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        AuthContext.requireAdmin();
        return ApiResponse.ok(operationLogService.search(keyword, success, page, size));
    }
}
