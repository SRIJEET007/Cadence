package weekly.goals.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import weekly.goals.dto.CreateGoalRequest;
import weekly.goals.dto.GoalResponse;
import weekly.goals.dto.GoalStatusRequest;
import weekly.goals.dto.UpdateGoalRequest;
import weekly.goals.service.GoalService;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/goals")
@RequiredArgsConstructor
public class GoalController {

	private final GoalService goalService;

	@GetMapping
	public List<GoalResponse> getGoalsForWeek(
		@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate weekStart
	) {
		return goalService.getGoalsForWeek(weekStart);
	}

	@GetMapping("/{id}")
	public GoalResponse getGoal(@PathVariable Long id) {
		return goalService.getGoal(id);
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public GoalResponse createGoal(@Valid @RequestBody CreateGoalRequest request) {
		return goalService.createGoal(request);
	}

	@PatchMapping("/{id}")
	public GoalResponse updateGoal(@PathVariable Long id, @Valid @RequestBody UpdateGoalRequest request) {
		return goalService.updateGoal(id, request);
	}

	@PatchMapping("/{id}/toggle")
	public GoalResponse toggleGoal(@PathVariable Long id) {
		return goalService.toggleGoal(id);
	}

	@PatchMapping("/{id}/status")
	public GoalResponse updateGoalStatus(@PathVariable Long id, @Valid @RequestBody GoalStatusRequest request) {
		return goalService.updateGoalStatus(id, request);
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void deleteGoal(@PathVariable Long id) {
		goalService.deleteGoal(id);
	}
}
