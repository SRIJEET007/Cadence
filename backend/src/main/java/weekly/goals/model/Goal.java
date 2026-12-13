package weekly.goals.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(
	name = "goals",
	indexes = {
		@Index(name = "idx_goals_week_start_date", columnList = "week_start_date"),
		@Index(name = "idx_goals_completed_date", columnList = "completed_date")
	}
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Goal {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, length = 255)
	private String title;

	@Column(length = 1000)
	private String description;

	@Column(name = "week_start_date", nullable = false)
	private LocalDate weekStartDate;

	@Column(nullable = false)
	@Builder.Default
	private boolean completed = false;

	@Column(name = "completed_date")
	private LocalDate completedDate;

	@Column(name = "completed_at")
	private LocalDateTime completedAt;

	@Column(name = "created_at", nullable = false, updatable = false)
	private LocalDateTime createdAt;

	@Column(name = "updated_at", nullable = false)
	private LocalDateTime updatedAt;

	@PrePersist
	protected void onCreate() {
		LocalDateTime now = LocalDateTime.now();
		this.createdAt = now;
		this.updatedAt = now;
	}

	@PreUpdate
	protected void onUpdate() {
		this.updatedAt = LocalDateTime.now();
	}

	public void markCompleted(LocalDate date) {
		this.completed = true;
		this.completedDate = date != null ? date : LocalDate.now();
		this.completedAt = LocalDateTime.now();
	}

	public void markIncomplete() {
		this.completed = false;
		this.completedDate = null;
		this.completedAt = null;
	}
}
