package weekly.goals.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import weekly.goals.model.Goal;

import java.time.LocalDate;
import java.util.List;

public interface GoalRepository extends JpaRepository<Goal, Long> {

	List<Goal> findAllByWeekStartDateOrderByCreatedAtAsc(LocalDate weekStartDate);

	List<Goal> findAllByWeekStartDateBetweenOrderByWeekStartDateAscCreatedAtAsc(LocalDate startDate, LocalDate endDate);

	@Query("""
		SELECT g.completedDate AS date, COUNT(g) AS count
		FROM Goal g
		WHERE g.completed = true
		  AND g.completedDate BETWEEN :startDate AND :endDate
		GROUP BY g.completedDate
		ORDER BY g.completedDate ASC
		""")
	List<DailyCountProjection> countCompletedByDateBetween(
		@Param("startDate") LocalDate startDate,
		@Param("endDate") LocalDate endDate
	);

	interface DailyCountProjection {
		LocalDate getDate();
		long getCount();
	}
}
