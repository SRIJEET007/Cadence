package weekly.goals.dto;

import java.util.List;

public record MonthlyAnalyticsResponse(
	int year,
	int month,
	long totalGoals,
	long completedGoals,
	double completionRate,
	long totalAchievedInMonth,
	long activeDays,
	HeatmapDayResponse bestDay,
	List<WeeklyBreakdownResponse> weeklyBreakdown
) {
}
