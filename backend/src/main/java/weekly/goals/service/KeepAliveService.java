package weekly.goals.service;

import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;

@Service
public class KeepAliveService {

	public Map<String, Object> getHealthStatus() {
		return Map.of(
			"status", "ok",
			"service", "cadence",
			"timestamp", Instant.now().toString()
		);
	}
}
