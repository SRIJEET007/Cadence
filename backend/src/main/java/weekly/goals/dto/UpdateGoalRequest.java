package weekly.goals.dto;

import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record UpdateGoalRequest(
	@Size(max = 255, message = "Title must be at most 255 characters")
	String title,

	@Size(max = 1000, message = "Description must be at most 1000 characters")
	String description,

	LocalDate weekStartDate
) {
}
