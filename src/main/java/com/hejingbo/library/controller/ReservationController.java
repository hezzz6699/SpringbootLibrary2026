package com.hejingbo.library.controller;

import com.hejingbo.library.aop.LogOperation;
import com.hejingbo.library.common.ApiResponse;
import com.hejingbo.library.common.PageResult;
import com.hejingbo.library.dto.BorrowRequest;
import com.hejingbo.library.dto.ReservationView;
import com.hejingbo.library.security.AuthContext;
import com.hejingbo.library.service.ReservationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reservations")
@RequiredArgsConstructor
public class ReservationController {

    private final ReservationService reservationService;

    @PostMapping
    @LogOperation("预约图书")
    public ApiResponse<ReservationView> create(@Valid @RequestBody BorrowRequest request) {
        return ApiResponse.ok("预约成功", reservationService.create(request.bookId(), AuthContext.get()));
    }

    @GetMapping("/my")
    public ApiResponse<PageResult<ReservationView>> myReservations(
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ApiResponse.ok(reservationService.search(null, status, AuthContext.get().getId(), page, size));
    }

    @GetMapping
    public ApiResponse<PageResult<ReservationView>> allReservations(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        AuthContext.requireStaff();
        return ApiResponse.ok(reservationService.search(keyword, status, null, page, size));
    }

    @DeleteMapping("/{id}")
    @LogOperation("取消预约")
    public ApiResponse<Void> cancel(@PathVariable String id) {
        reservationService.cancel(id, AuthContext.get());
        return ApiResponse.ok();
    }
}
