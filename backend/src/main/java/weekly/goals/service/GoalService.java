package weekly.goals.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import weekly.goals.dto.CreateGoalRequest;
import weekly.goals.dto.GoalResponse;
import weekly.goals.dto.GoalStatusRequest;
import weekly.goals.dto.UpdateGoalRequest;
import weekly.goals.exception.GoalNotFoundException;
import weekly.goals.model.Goal;
import weekly.goals.repository.GoalRepository;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.List;

@Service
@RequiredArgsConstructor
public class GoalService {

	private final GoalRepository goalRepository;

	@Transactional(readOnly = true)
	public List<GoalResponse> getGoalsForWeek(LocalDate date) {
		LocalDate weekStart = normalizeToWeekStart(date);
		return goalRepository.findAllByWeekStartDateOrderByCreatedAtAsc(weekStart)
			.stream()
			.map(GoalResponse::from)
			.toList();
	}

	@Transactional(readOnly = true)
	public GoalResponse getGoal(Long id) {
		return GoalResponse.from(findGoalOrThrow(id));
	}

	@Transactional
	public GoalResponse createGoal(CreateGoalRequest request) {
		Goal goal = Goal.builder()
			.title(request.title().trim())
			.description(request.description() != null ? request.description().trim() : null)
			.weekStartDate(normalizeToWeekStart(request.weekStartDate()))
			.build();
		return GoalResponse.from(goalRepository.save(goal));
	}

	@Transactional
	public GoalResponse updateGoal(Long id, UpdateGoalRequest request) {
		Goal goal = findGoalOrThrow(id);

		if (request.title() != null) {
			String trimmed = request.title().trim();
			if (trimmed.isEmpty()) {
				throw new IllegalArgumentException("Title must not be blank");
			}
			goal.setTitle(trimmed);
		}
		if (request.description() != null) {
			goal.setDescription(request.description().trim());
		}
		if (request.weekStartDate() != null) {
			goal.setWeekStartDate(normalizeToWeekStart(request.weekStartDate()));
		}

		return GoalResponse.from(goalRepository.save(goal));
	}

	@Transactional
	public GoalResponse toggleGoal(Long id) {
		Goal goal = findGoalOrThrow(id);
		if (goal.isCompleted()) {
			goal.markIncomplete();
		} else {
			goal.markCompleted(LocalDate.now());
		}
		return GoalResponse.from(goalRepository.save(goal));
	}

	@Transactional
	public GoalResponse updateGoalStatus(Long id, GoalStatusRequest request) {
		Goal goal = findGoalOrThrow(id);
		if (Boolean.TRUE.equals(request.completed())) {
			goal.markCompleted(request.completedDate());
		} else {
			goal.markIncomplete();
		}
		return GoalResponse.from(goalRepository.save(goal));
	}

	@Transactional
	public void deleteGoal(Long id) {
		Goal goal = findGoalOrThrow(id);
		goalRepository.delete(goal);
	}

	public static LocalDate normalizeToWeekStart(LocalDate date) {
		LocalDate target = date != null ? date : LocalDate.now();
		return target.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
	}

	private Goal findGoalOrThrow(Long id) {
		return goalRepository.findById(id)
			.orElseThrow(() -> new GoalNotFoundException(id));
	}
}
