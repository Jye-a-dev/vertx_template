package com.template.vertx.common.handler;

import io.vertx.core.Handler;
import io.vertx.core.http.HttpServerResponse;
import io.vertx.ext.web.RoutingContext;

/** Applies baseline HTTP security response headers across all endpoints. */
public final class SecurityHeadersHandler implements Handler<RoutingContext> {

  private final String swaggerPath;
  private final boolean isProduction;

  public SecurityHeadersHandler(String swaggerPath, boolean isProduction) {
    this.swaggerPath = swaggerPath;
    this.isProduction = isProduction;
  }

  @Override
  public void handle(RoutingContext ctx) {
    HttpServerResponse response = ctx.response();
    response.putHeader("X-Content-Type-Options", "nosniff");
    response.putHeader("X-Frame-Options", "DENY");
    response.putHeader("Referrer-Policy", "no-referrer");
    response.putHeader("X-XSS-Protection", "0");
    response.putHeader("Permissions-Policy", "geolocation=(), microphone=(), camera=()");

    if (isProduction) {
      response.putHeader("Strict-Transport-Security", "max-age=31536000; includeSubDomains");
    }

    String path = ctx.normalizedPath();
    if (path != null && path.startsWith(swaggerPath)) {
      response.putHeader(
          "Content-Security-Policy",
          "default-src 'self'; script-src 'self'; style-src 'self' 'unsafe-inline'; "
              + "img-src 'self' data:; font-src 'self' data:; connect-src 'self'");
    } else {
      response.putHeader("Content-Security-Policy", "default-src 'none'; frame-ancestors 'none'");
    }

    ctx.next();
  }
}
