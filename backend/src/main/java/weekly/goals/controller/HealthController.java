package weekly.goals.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import weekly.goals.service.KeepAliveService;

import java.util.Map;

@RestController
@RequiredArgsConstructor
public class HealthController {

	private final KeepAliveService keepAliveService;

	@GetMapping({"/", "/api/health"})
	public Map<String, Object> health() {
		return keepAliveService.getHealthStatus();
	}
}
