package weekly.goals;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import weekly.goals.model.Goal;
import weekly.goals.repository.GoalRepository;

import java.time.LocalDate;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class GoalTrackingIntegrationTests {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private GoalRepository goalRepository;

	@BeforeEach
	void setUp() {
		goalRepository.deleteAll();
	}

	@Test
	void createListToggleUpdateAndDeleteGoal() throws Exception {
		// 2026-12-09 is a Wednesday -> should normalize to Monday 2026-12-07
		String createBody = """
			{
			  "title": "Run 15km this week",
			  "description": "3 runs of 5km",
			  "weekStartDate": "2026-12-09"
			}
			""";

		mockMvc.perform(post("/api/goals")
				.contentType(MediaType.APPLICATION_JSON)
				.content(createBody))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.title", is("Run 15km this week")))
			.andExpect(jsonPath("$.weekStartDate", is("2026-12-07")))
			.andExpect(jsonPath("$.completed", is(false)))
			.andExpect(jsonPath("$.completedDate", nullValue()));

		Long goalId = goalRepository.findAll().getFirst().getId();

		// List by any date in that week
		mockMvc.perform(get("/api/goals").param("weekStart", "2026-12-11"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$", hasSize(1)))
			.andExpect(jsonPath("$[0].id", is(goalId.intValue())));

		// Toggle -> completed = true
		mockMvc.perform(patch("/api/goals/{id}/toggle", goalId))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.completed", is(true)))
			.andExpect(jsonPath("$.completedDate", is(LocalDate.now().toString())));

		// Toggle again -> completed = false
		mockMvc.perform(patch("/api/goals/{id}/toggle", goalId))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.completed", is(false)))
			.andExpect(jsonPath("$.completedDate", nullValue()));

		// Update title
		mockMvc.perform(patch("/api/goals/{id}", goalId)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"title": "Run 20km this week"}
					"""))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.title", is("Run 20km this week")));

		// Delete
		mockMvc.perform(delete("/api/goals/{id}", goalId))
			.andExpect(status().isNoContent());

		// Get after delete -> 404
		mockMvc.perform(get("/api/goals/{id}", goalId))
			.andExpect(status().isNotFound());
	}

	@Test
	void heatmapAndMonthlyAnalyticsReflectAchievements() throws Exception {
		Goal g1 = Goal.builder()
			.title("Goal 1")
			.weekStartDate(LocalDate.of(2026, 12, 7))
			.build();
		g1.markCompleted(LocalDate.of(2026, 12, 8));

		Goal g2 = Goal.builder()
			.title("Goal 2")
			.weekStartDate(LocalDate.of(2026, 12, 7))
			.build();
		g2.markCompleted(LocalDate.of(2026, 12, 8));

		Goal g3 = Goal.builder()
			.title("Goal 3")
			.weekStartDate(LocalDate.of(2026, 12, 7))
			.build(); // incomplete

		Goal g4 = Goal.builder()
			.title("Goal 4")
			.weekStartDate(LocalDate.of(2026, 12, 14))
			.build();
		g4.markCompleted(LocalDate.of(2026, 12, 15));

		goalRepository.saveAll(java.util.List.of(g1, g2, g3, g4));

		// Heatmap for Dec 2026
		mockMvc.perform(get("/api/analytics/heatmap")
				.param("startDate", "2026-12-01")
				.param("endDate", "2026-12-31"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.totalAchieved", is(3)))
			.andExpect(jsonPath("$.days", hasSize(2)))
			.andExpect(jsonPath("$.days[0].date", is("2026-12-08")))
			.andExpect(jsonPath("$.days[0].count", is(2)))
			.andExpect(jsonPath("$.days[1].date", is("2026-12-15")))
			.andExpect(jsonPath("$.days[1].count", is(1)));

		// Monthly analytics for Dec 2026
		mockMvc.perform(get("/api/analytics/monthly")
				.param("year", "2026")
				.param("month", "12"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.year", is(2026)))
			.andExpect(jsonPath("$.month", is(12)))
			.andExpect(jsonPath("$.totalGoals", is(4)))
			.andExpect(jsonPath("$.completedGoals", is(3)))
			.andExpect(jsonPath("$.completionRate", is(75.0)))
			.andExpect(jsonPath("$.totalAchievedInMonth", is(3)))
			.andExpect(jsonPath("$.activeDays", is(2)))
			.andExpect(jsonPath("$.bestDay.date", is("2026-12-08")))
			.andExpect(jsonPath("$.bestDay.count", is(2)))
			.andExpect(jsonPath("$.weeklyBreakdown", hasSize(2)))
			.andExpect(jsonPath("$.weeklyBreakdown[0].weekStartDate", is("2026-12-07")))
			.andExpect(jsonPath("$.weeklyBreakdown[0].totalGoals", is(3)))
			.andExpect(jsonPath("$.weeklyBreakdown[0].completedGoals", is(2)))
			.andExpect(jsonPath("$.weeklyBreakdown[1].weekStartDate", is("2026-12-14")))
			.andExpect(jsonPath("$.weeklyBreakdown[1].totalGoals", is(1)))
			.andExpect(jsonPath("$.weeklyBreakdown[1].completedGoals", is(1)));
	}
}
