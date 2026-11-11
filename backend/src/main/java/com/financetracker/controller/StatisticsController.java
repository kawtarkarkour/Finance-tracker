package com.financetracker.controller;

import com.financetracker.dto.response.StatisticsResponse;
import com.financetracker.model.User;
import com.financetracker.service.StatisticsService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.time.YearMonth;

@RestController
@RequestMapping("/api/v1/statistics")
@RequiredArgsConstructor
public class StatisticsController {

    private final StatisticsService statisticsService;

    @GetMapping
    public StatisticsResponse getStatistics(
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Integer month,
            @AuthenticationPrincipal User user) {
        YearMonth currentMonth = YearMonth.now();
        int selectedYear = year == null ? currentMonth.getYear() : year;
        int selectedMonth = month == null ? currentMonth.getMonthValue() : month;
        if (selectedYear < 1 || selectedYear > 9999 || selectedMonth < 1 || selectedMonth > 12) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A valid year and month are required");
        }
        return statisticsService.getStatistics(user, YearMonth.of(selectedYear, selectedMonth));
    }
}
