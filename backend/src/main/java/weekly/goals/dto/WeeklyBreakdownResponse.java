package weekly.goals.dto;

import java.time.LocalDate;

public record WeeklyBreakdownResponse(
	LocalDate weekStartDate,
	long totalGoals,
	long completedGoals,
	double completionRate
) {
}
