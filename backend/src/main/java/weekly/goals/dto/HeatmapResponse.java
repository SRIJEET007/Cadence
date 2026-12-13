package weekly.goals.dto;

import java.time.LocalDate;
import java.util.List;

public record HeatmapResponse(
	LocalDate startDate,
	LocalDate endDate,
	long totalAchieved,
	List<HeatmapDayResponse> days
) {
}
