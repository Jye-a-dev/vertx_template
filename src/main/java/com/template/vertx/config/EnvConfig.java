package com.template.vertx.config;

import io.github.cdimascio.dotenv.Dotenv;
import java.net.URI;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Validated application configuration loaded with fail-fast checks from environment variables and
 * {@code .env}.
 */
public record EnvConfig(
    String appEnv,
    int port,
    String appUrl,
    String apiPrefix,
    String swaggerPath,
    List<String> corsOrigins,
    int rateLimitMaxRequests,
    int rateLimitWindowSeconds) {

  private static final int MIN_PORT = 1;
  private static final int MAX_PORT = 65535;
  private static final int DEFAULT_RATE_LIMIT_MAX = 120;
  private static final int DEFAULT_RATE_LIMIT_WINDOW_SECONDS = 60;

  /**
   * Loads and validates configuration from system environment variables and optional {@code .env}.
   */
  public static EnvConfig load() {
    Dotenv dotenv = Dotenv.configure().ignoreIfMalformed().ignoreIfMissing().load();

    String appEnv = readRequired(dotenv, "APP_ENV", "development").toLowerCase(Locale.ROOT);
    if (!List.of("development", "test", "staging", "production").contains(appEnv)) {
      throw new IllegalStateException(
          "Invalid APP_ENV '%s'. Expected one of: development, test, staging, production"
              .formatted(appEnv));
    }

    int port = parseIntInRange(readRequired(dotenv, "PORT", "3000"), "PORT", MIN_PORT, MAX_PORT);
    String appUrl = validateUrl(readRequired(dotenv, "APP_URL", "http://localhost:" + port));
    String apiPrefix =
        normalizePathPrefix(readRequired(dotenv, "API_PREFIX", "/api"), "API_PREFIX");
    String swaggerPath =
        normalizePathPrefix(readRequired(dotenv, "SWAGGER_PATH", "/docs"), "SWAGGER_PATH");
    List<String> corsOrigins = parseCorsOrigins(readRequired(dotenv, "CORS_ORIGIN", "*"));

    int rateLimitMax =
        parseIntInRange(
            readOptional(dotenv, "RATE_LIMIT_MAX", String.valueOf(DEFAULT_RATE_LIMIT_MAX)),
            "RATE_LIMIT_MAX",
            1,
            100_000);
    int rateLimitWindow =
        parseIntInRange(
            readOptional(
                dotenv,
                "RATE_LIMIT_WINDOW_SECONDS",
                String.valueOf(DEFAULT_RATE_LIMIT_WINDOW_SECONDS)),
            "RATE_LIMIT_WINDOW_SECONDS",
            1,
            86_400);

    return new EnvConfig(
        appEnv, port, appUrl, apiPrefix, swaggerPath, corsOrigins, rateLimitMax, rateLimitWindow);
  }

  public boolean isProduction() {
    return "production".equals(appEnv);
  }

  public String docsJsonPath() {
    return swaggerPath + "-json";
  }

  private static String readRequired(Dotenv dotenv, String key, String fallback) {
    String sysVal = System.getenv(key);
    if (sysVal != null && !sysVal.isBlank()) {
      return sysVal.trim();
    }
    String dotenvVal = dotenv.get(key);
    if (dotenvVal != null && !dotenvVal.isBlank()) {
      return dotenvVal.trim();
    }
    if (fallback != null) {
      return fallback;
    }
    throw new IllegalStateException("Missing required environment variable: " + key);
  }

  private static String readOptional(Dotenv dotenv, String key, String fallback) {
    return readRequired(dotenv, key, fallback);
  }

  private static int parseIntInRange(String raw, String key, int min, int max) {
    try {
      int value = Integer.parseInt(raw);
      if (value < min || value > max) {
        throw new IllegalStateException(
            "%s must be between %d and %d, got: %d".formatted(key, min, max, value));
      }
      return value;
    } catch (NumberFormatException ex) {
      throw new IllegalStateException("%s must be an integer, got: '%s'".formatted(key, raw), ex);
    }
  }

  private static String validateUrl(String url) {
    try {
      URI uri = URI.create(url);
      if (uri.getScheme() == null || uri.getHost() == null) {
        throw new IllegalStateException("APP_URL must include scheme and host, got: " + url);
      }
      return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    } catch (IllegalArgumentException ex) {
      throw new IllegalStateException("Invalid APP_URL: " + url, ex);
    }
  }

  private static String normalizePathPrefix(String raw, String key) {
    String trimmed = raw.trim();
    if (!trimmed.startsWith("/")) {
      throw new IllegalStateException("%s must start with '/', got: '%s'".formatted(key, raw));
    }
    if (trimmed.length() > 1 && trimmed.endsWith("/")) {
      return trimmed.substring(0, trimmed.length() - 1);
    }
    return trimmed;
  }

  private static List<String> parseCorsOrigins(String raw) {
    List<String> origins =
        Arrays.stream(raw.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
    if (origins.isEmpty()) {
      throw new IllegalStateException("CORS_ORIGIN must not be empty");
    }
    return origins;
  }
}
