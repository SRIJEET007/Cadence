package weekly.goals.dto;

import weekly.goals.model.Goal;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record GoalResponse(
	Long id,
	String title,
	String description,
	LocalDate weekStartDate,
	boolean completed,
	LocalDate completedDate,
	LocalDateTime completedAt,
	LocalDateTime createdAt,
	LocalDateTime updatedAt
) {
	public static GoalResponse from(Goal goal) {
		return new GoalResponse(
			goal.getId(),
			goal.getTitle(),
			goal.getDescription(),
			goal.getWeekStartDate(),
			goal.isCompleted(),
			goal.getCompletedDate(),
			goal.getCompletedAt(),
			goal.getCreatedAt(),
			goal.getUpdatedAt()
		);
	}
}
