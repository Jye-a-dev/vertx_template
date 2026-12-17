package com.template.vertx.common.handler;

import com.template.vertx.config.EnvConfig;
import io.vertx.core.http.HttpMethod;
import io.vertx.ext.web.handler.CorsHandler;
import java.util.Set;

/** Factory for configuring {@link CorsHandler} from {@link EnvConfig}. */
public final class CorsSetup {

  private static final Set<HttpMethod> ALLOWED_METHODS =
      Set.of(
          HttpMethod.GET,
          HttpMethod.POST,
          HttpMethod.PUT,
          HttpMethod.PATCH,
          HttpMethod.DELETE,
          HttpMethod.OPTIONS);

  private static final Set<String> ALLOWED_HEADERS =
      Set.of("Content-Type", "Authorization", "X-Request-ID", "Accept", "Origin");

  private static final Set<String> EXPOSED_HEADERS =
      Set.of("X-Request-ID", "X-RateLimit-Limit", "X-RateLimit-Remaining", "X-RateLimit-Reset");

  private CorsSetup() {}

  public static CorsHandler create(EnvConfig config) {
    CorsHandler cors =
        CorsHandler.create()
            .allowedMethods(ALLOWED_METHODS)
            .allowedHeaders(ALLOWED_HEADERS)
            .exposedHeaders(EXPOSED_HEADERS)
            .maxAgeSeconds(3600);

    boolean wildcard = config.corsOrigins().contains("*");
    if (wildcard) {
      cors.addOrigin("*");
    } else {
      cors.addOrigins(config.corsOrigins()).allowCredentials(true);
    }
    return cors;
  }
}
