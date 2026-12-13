package weekly.goals.dto;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record GoalStatusRequest(
	@NotNull(message = "Completed status is required")
	Boolean completed,

	LocalDate completedDate
) {
}
