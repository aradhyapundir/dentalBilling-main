package com.chauhan.dental.clinic;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.web.client.RestTemplate;

@SpringBootApplication
@EnableAsync
public class ClinicApplication {

	public static void main(String[] args) {
		Map<String, String> envFile = loadDotenvFile();

		setSystemPropertyIfMissing("SPRING_DATA_MONGODB_URI",
			getEnvValue(envFile, "SPRING_DATA_MONGODB_URI", "MONGODB_URI"));
		setSystemPropertyIfMissing("SPRING_MAIL_HOST",
			getEnvValue(envFile, "SPRING_MAIL_HOST", "MAIL_HOST"));
		setSystemPropertyIfMissing("SPRING_MAIL_PORT",
			getEnvValue(envFile, "SPRING_MAIL_PORT", "MAIL_PORT"));
		setSystemPropertyIfMissing("SPRING_MAIL_USERNAME",
			getEnvValue(envFile, "SPRING_MAIL_USERNAME", "USERNAME"));
		setSystemPropertyIfMissing("SPRING_MAIL_PASSWORD",
			getEnvValue(envFile, "SPRING_MAIL_PASSWORD", "PASSWORD"));
		setSystemPropertyIfMissing("SPRING_MAIL_FROM",
			getEnvValue(envFile, "SPRING_MAIL_FROM", "FROM", "USERNAME"));

		setSystemPropertyIfMissing("sendgrid.api.key",
			getEnvValue(envFile, "SENDGRID_API_KEY", "sendgrid.api.key"));
		setSystemPropertyIfMissing("sendgrid.from",
			getEnvValue(envFile, "SENDGRID_FROM_EMAIL", "sendgrid.from", "FROM", "SPRING_MAIL_FROM", "USERNAME"));
		setSystemPropertyIfMissing("sendgrid.from-name",
			getEnvValue(envFile, "SENDGRID_FROM_NAME", "sendgrid.from-name", "SENDGRID_FROM_NAME"));

		SpringApplication.run(ClinicApplication.class, args);
	}

	private static Map<String, String> loadDotenvFile() {
		Path path = Path.of(".env");
		if (!Files.exists(path)) {
			return Map.of();
		}

		try {
			return Files.lines(path)
				.filter(line -> !line.isBlank())
				.map(String::trim)
				.filter(line -> !line.startsWith("#"))
				.map(line -> {
					int idx = line.indexOf('=');
					if (idx <= 0) {
						return null;
					}
					String key = line.substring(0, idx).trim();
					String value = line.substring(idx + 1).trim();
					if ((value.startsWith("\"") && value.endsWith("\"")) ||
						(value.startsWith("'") && value.endsWith("'"))) {
						value = value.substring(1, value.length() - 1);
					}
					return Map.entry(key, value);
				})
				.filter(entry -> entry != null)
				.collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
		} catch (IOException e) {
			System.err.println("Warning: failed to read .env file: " + e.getMessage());
			return Map.of();
		}
	}

	private static String getEnvValue(Map<String, String> envFile, String... keys) {
		for (String key : keys) {
			String value = System.getenv(key);
			if (value != null && !value.isBlank()) {
				return value;
			}
			value = envFile.get(key);
			if (value != null && !value.isBlank()) {
				return value;
			}
		}
		return null;
	}

	private static void setSystemPropertyIfMissing(String key, String value) {
		if (value != null && System.getenv(key) == null && System.getProperty(key) == null) {
			System.setProperty(key, value);
		}
	}

	@Bean
	public RestTemplate restTemplate() {
		return new RestTemplate();
	}

}
