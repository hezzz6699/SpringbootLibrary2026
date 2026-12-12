package com.hejingbo.library.controller;

import com.hejingbo.library.common.ApiResponse;
import com.hejingbo.library.dto.LoanView;
import com.hejingbo.library.dto.MonthlyBorrowView;
import com.hejingbo.library.dto.OverviewView;
import com.hejingbo.library.dto.PopularBookView;
import com.hejingbo.library.service.StatisticsService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/statistics")
@RequiredArgsConstructor
public class StatisticsController {

    private final StatisticsService statisticsService;

    @GetMapping("/overview")
    public ApiResponse<OverviewView> overview() {
        return ApiResponse.ok(statisticsService.overview());
    }

    @GetMapping("/popular")
    public ApiResponse<List<PopularBookView>> popular() {
        return ApiResponse.ok(statisticsService.popularBooks());
    }

    @GetMapping("/monthly")
    public ApiResponse<List<MonthlyBorrowView>> monthly() {
        return ApiResponse.ok(statisticsService.monthlyBorrows());
    }

    @GetMapping("/recent-loans")
    public ApiResponse<List<LoanView>> recentLoans() {
        return ApiResponse.ok(statisticsService.recentLoans());
    }
}
