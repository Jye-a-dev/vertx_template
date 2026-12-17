package com.template.vertx.modules.health;

import com.template.vertx.common.handler.JsonResponses;
import com.template.vertx.config.EnvConfig;
import io.vertx.ext.web.RoutingContext;
import io.vertx.ext.web.openapi.router.RouterBuilder;
import java.lang.management.ManagementFactory;

/** Controller exposing the health check endpoint defined in OpenAPI ({@code getHealth}). */
public final class HealthController {

  private final EnvConfig config;

  public HealthController(EnvConfig config) {
    this.config = config;
  }

  public void registerRoutes(RouterBuilder routerBuilder) {
    routerBuilder.getRoute("getHealth").addHandler(this::getHealth);
  }

  private void getHealth(RoutingContext ctx) {
    long uptimeSeconds = ManagementFactory.getRuntimeMXBean().getUptime() / 1000L;
    HealthStatus status = new HealthStatus("UP", config.appEnv(), uptimeSeconds);
    JsonResponses.sendOk(ctx, status, "Service is healthy");
  }
}
