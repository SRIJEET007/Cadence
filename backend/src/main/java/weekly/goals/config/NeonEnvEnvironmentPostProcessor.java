package weekly.goals.config;

import org.springframework.boot.EnvironmentPostProcessor;
import org.springframework.boot.SpringApplication;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;

import java.io.IOException;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class NeonEnvEnvironmentPostProcessor implements EnvironmentPostProcessor {

	@Override
	public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
		if (environment.acceptsProfiles(profiles -> profiles.test("test"))) {
			return;
		}
		if (environment.containsProperty("SPRING_DATASOURCE_URL")) {
			return;
		}

		String databaseUrl = resolveDatabaseUrl();
		if (databaseUrl == null || databaseUrl.isBlank()) {
			return;
		}

		if (databaseUrl.startsWith("jdbc:")) {
			environment.getPropertySources().addFirst(
				new MapPropertySource("neonEnv", Map.of("spring.datasource.url", databaseUrl))
			);
			return;
		}

		URI uri = URI.create(databaseUrl);
		if (!"postgres".equals(uri.getScheme()) && !"postgresql".equals(uri.getScheme())) {
			return;
		}

		StringBuilder jdbcUrl = new StringBuilder("jdbc:postgresql://").append(uri.getHost());
		if (uri.getPort() != -1) {
			jdbcUrl.append(':').append(uri.getPort());
		}
		jdbcUrl.append(uri.getRawPath());
		if (uri.getRawQuery() != null && !uri.getRawQuery().isBlank()) {
			jdbcUrl.append('?').append(uri.getRawQuery());
		}

		Map<String, Object> props = new HashMap<>();
		props.put("spring.datasource.url", jdbcUrl.toString());

		String userInfo = uri.getRawUserInfo();
		if (userInfo != null && !userInfo.isBlank()) {
			int colonIdx = userInfo.indexOf(':');
			if (colonIdx >= 0) {
				props.put("spring.datasource.username", decode(userInfo.substring(0, colonIdx)));
				props.put("spring.datasource.password", decode(userInfo.substring(colonIdx + 1)));
			} else {
				props.put("spring.datasource.username", decode(userInfo));
			}
		}

		environment.getPropertySources().addFirst(new MapPropertySource("neonEnv", props));
	}

	private static String resolveDatabaseUrl() {
		String envUrl = System.getenv("DATABASE_URL");
		if (envUrl != null && !envUrl.isBlank()) {
			return stripQuotes(envUrl.trim());
		}

		for (Path candidate : List.of(Path.of(".env.local"), Path.of("..", ".env.local"), Path.of(".env"), Path.of("..", ".env"))) {
			if (Files.isRegularFile(candidate)) {
				String found = readKeyFromEnvFile(candidate, "DATABASE_URL");
				if (found != null && !found.isBlank()) {
					return found;
				}
			}
		}
		return null;
	}

	private static String readKeyFromEnvFile(Path path, String key) {
		try {
			for (String rawLine : Files.readAllLines(path, StandardCharsets.UTF_8)) {
				String line = rawLine.trim();
				if (line.isEmpty() || line.startsWith("#")) {
					continue;
				}
				if (line.startsWith("export ")) {
					line = line.substring(7).trim();
				}
				int eqIdx = line.indexOf('=');
				if (eqIdx <= 0) {
					continue;
				}
				String k = line.substring(0, eqIdx).trim();
				if (key.equals(k)) {
					return stripQuotes(line.substring(eqIdx + 1).trim());
				}
			}
		} catch (IOException ignored) {
		}
		return null;
	}

	private static String stripQuotes(String value) {
		if (value.length() >= 2 && ((value.startsWith("\"") && value.endsWith("\"")) || (value.startsWith("'") && value.endsWith("'")))) {
			return value.substring(1, value.length() - 1);
		}
		return value;
	}

	private static String decode(String value) {
		return URLDecoder.decode(value, StandardCharsets.UTF_8);
	}
}
