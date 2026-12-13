package weekly.goals.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import weekly.goals.dto.HeatmapResponse;
import weekly.goals.dto.MonthlyAnalyticsResponse;
import weekly.goals.service.AnalyticsService;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/analytics")
@RequiredArgsConstructor
public class AnalyticsController {

	private final AnalyticsService analyticsService;

	@GetMapping("/heatmap")
	public HeatmapResponse getHeatmap(
		@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
		@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
		@RequestParam(required = false) Integer year
	) {
		return analyticsService.getHeatmap(startDate, endDate, year);
	}

	@GetMapping("/monthly")
	public MonthlyAnalyticsResponse getMonthlyAnalytics(
		@RequestParam(required = false) Integer year,
		@RequestParam(required = false) Integer month
	) {
		return analyticsService.getMonthlyAnalytics(year, month);
	}
}
