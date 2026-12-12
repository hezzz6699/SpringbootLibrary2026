package com.hejingbo.library.controller;

import com.hejingbo.library.aop.LogOperation;
import com.hejingbo.library.common.ApiResponse;
import com.hejingbo.library.common.PageResult;
import com.hejingbo.library.dto.BorrowRequest;
import com.hejingbo.library.dto.LoanView;
import com.hejingbo.library.security.AuthContext;
import com.hejingbo.library.service.LoanService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/loans")
@RequiredArgsConstructor
public class LoanController {

    private final LoanService loanService;

    @PostMapping("/borrow")
    @LogOperation("借阅图书")
    public ApiResponse<LoanView> borrow(@Valid @RequestBody BorrowRequest request) {
        return ApiResponse.ok("借阅成功", loanService.borrow(request.bookId(), AuthContext.get()));
    }

    @PostMapping("/{id}/return")
    @LogOperation("归还图书")
    public ApiResponse<LoanView> returnBook(@PathVariable String id) {
        return ApiResponse.ok("归还成功", loanService.returnBook(id, AuthContext.get()));
    }

    @GetMapping("/my")
    public ApiResponse<PageResult<LoanView>> myLoans(
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ApiResponse.ok(loanService.search(null, status, AuthContext.get().getId(), page, size));
    }

    @GetMapping
    public ApiResponse<PageResult<LoanView>> allLoans(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        AuthContext.requireStaff();
        return ApiResponse.ok(loanService.search(keyword, status, null, page, size));
    }
}
