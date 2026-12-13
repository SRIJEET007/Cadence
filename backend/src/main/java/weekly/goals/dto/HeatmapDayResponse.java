package weekly.goals.dto;

import java.time.LocalDate;

public record HeatmapDayResponse(
	LocalDate date,
	long count
) {
}
