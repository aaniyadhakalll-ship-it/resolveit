package com.resolveit.reporting;

import com.resolveit.reporting.dto.ReportDtos.CategoryCount;
import com.resolveit.reporting.dto.ReportDtos.PriorityCount;
import com.resolveit.reporting.dto.ReportDtos.Summary;
import com.resolveit.reporting.dto.ReportDtos.TrendPoint;
import com.resolveit.user.CurrentUserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/** Admin-only reporting (the /api/reports/** URL rule requires ROLE_ADMIN). */
@RestController
@RequestMapping("/api/reports")
@Tag(name = "Reports (admin)")
public class ReportController {

    private final ReportService reportService;
    private final CurrentUserService currentUserService;

    public ReportController(ReportService reportService, CurrentUserService currentUserService) {
        this.reportService = reportService;
        this.currentUserService = currentUserService;
    }

    @GetMapping("/summary")
    @Operation(summary = "Totals and average resolution time")
    public Summary summary() {
        return reportService.summary(currentUserService.require());
    }

    @GetMapping("/by-priority")
    @Operation(summary = "Ticket count per priority")
    public List<PriorityCount> byPriority(@RequestParam(defaultValue = "false") boolean openOnly) {
        return reportService.byPriority(openOnly, currentUserService.require());
    }

    @GetMapping("/by-category")
    @Operation(summary = "Ticket count per category")
    public List<CategoryCount> byCategory(@RequestParam(defaultValue = "false") boolean openOnly) {
        return reportService.byCategory(openOnly, currentUserService.require());
    }

    @GetMapping("/trends")
    @Operation(summary = "Created vs resolved per day or week (default: last 30 days, daily)")
    public List<TrendPoint> trends(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "day") String interval) {
        return reportService.trends(from, to, interval, currentUserService.require());
    }
}
