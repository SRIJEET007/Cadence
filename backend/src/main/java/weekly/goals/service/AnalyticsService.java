package weekly.goals.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import weekly.goals.dto.HeatmapDayResponse;
import weekly.goals.dto.HeatmapResponse;
import weekly.goals.dto.MonthlyAnalyticsResponse;
import weekly.goals.dto.WeeklyBreakdownResponse;
import weekly.goals.model.Goal;
import weekly.goals.repository.GoalRepository;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AnalyticsService {

	private final GoalRepository goalRepository;

	@Transactional(readOnly = true)
	public HeatmapResponse getHeatmap(LocalDate startDate, LocalDate endDate, Integer year) {
		LocalDate resolvedStart;
		LocalDate resolvedEnd;

		if (year != null && startDate == null && endDate == null) {
			resolvedStart = LocalDate.of(year, 1, 1);
			resolvedEnd = LocalDate.of(year, 12, 31);
		} else {
			resolvedEnd = endDate != null ? endDate : LocalDate.now();
			resolvedStart = startDate != null ? startDate : resolvedEnd.minusDays(364);
		}

		if (resolvedStart.isAfter(resolvedEnd)) {
			throw new IllegalArgumentException("startDate must not be after endDate");
		}

		List<HeatmapDayResponse> days = goalRepository.countCompletedByDateBetween(resolvedStart, resolvedEnd)
			.stream()
			.map(p -> new HeatmapDayResponse(p.getDate(), p.getCount()))
			.toList();

		long totalAchieved = days.stream()
			.mapToLong(HeatmapDayResponse::count)
			.sum();

		return new HeatmapResponse(resolvedStart, resolvedEnd, totalAchieved, days);
	}

	@Transactional(readOnly = true)
	public MonthlyAnalyticsResponse getMonthlyAnalytics(Integer year, Integer month) {
		LocalDate now = LocalDate.now();
		int resolvedYear = year != null ? year : now.getYear();
		int resolvedMonth = month != null ? month : now.getMonthValue();

		if (resolvedMonth < 1 || resolvedMonth > 12) {
			throw new IllegalArgumentException("month must be between 1 and 12");
		}

		YearMonth ym = YearMonth.of(resolvedYear, resolvedMonth);
		LocalDate monthStart = ym.atDay(1);
		LocalDate monthEnd = ym.atEndOfMonth();

		List<Goal> monthGoals = goalRepository
			.findAllByWeekStartDateBetweenOrderByWeekStartDateAscCreatedAtAsc(monthStart, monthEnd);

		long totalGoals = monthGoals.size();
		long completedGoals = monthGoals.stream().filter(Goal::isCompleted).count();
		double completionRate = calculateRate(completedGoals, totalGoals);

		Map<LocalDate, List<Goal>> byWeek = monthGoals.stream()
			.collect(Collectors.groupingBy(
				Goal::getWeekStartDate,
				LinkedHashMap::new,
				Collectors.toList()
			));

		List<WeeklyBreakdownResponse> weeklyBreakdown = byWeek.entrySet().stream()
			.map(entry -> {
				long weekTotal = entry.getValue().size();
				long weekCompleted = entry.getValue().stream().filter(Goal::isCompleted).count();
				return new WeeklyBreakdownResponse(
					entry.getKey(),
					weekTotal,
					weekCompleted,
					calculateRate(weekCompleted, weekTotal)
				);
			})
			.toList();

		List<HeatmapDayResponse> dailyAchievements = goalRepository.countCompletedByDateBetween(monthStart, monthEnd)
			.stream()
			.map(p -> new HeatmapDayResponse(p.getDate(), p.getCount()))
			.toList();

		long totalAchievedInMonth = dailyAchievements.stream()
			.mapToLong(HeatmapDayResponse::count)
			.sum();

		long activeDays = dailyAchievements.size();

		HeatmapDayResponse bestDay = dailyAchievements.stream()
			.max(Comparator.comparingLong(HeatmapDayResponse::count))
			.orElse(null);

		return new MonthlyAnalyticsResponse(
			resolvedYear,
			resolvedMonth,
			totalGoals,
			completedGoals,
			completionRate,
			totalAchievedInMonth,
			activeDays,
			bestDay,
			weeklyBreakdown
		);
	}

	private static double calculateRate(long completed, long total) {
		if (total == 0) {
			return 0.0;
		}
		return Math.round((completed * 100.0 / total) * 100.0) / 100.0;
	}
}
