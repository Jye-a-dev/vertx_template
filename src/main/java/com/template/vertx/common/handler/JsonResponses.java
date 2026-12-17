package com.template.vertx.common.handler;

import com.template.vertx.common.dto.ApiResponse;
import io.vertx.core.http.HttpHeaders;
import io.vertx.core.json.Json;
import io.vertx.ext.web.RoutingContext;

/** Utility methods for writing consistent JSON {@link ApiResponse} payloads. */
public final class JsonResponses {

  private static final String APPLICATION_JSON = "application/json; charset=utf-8";

  private JsonResponses() {}

  public static <T> void sendOk(RoutingContext ctx, T data, String message) {
    send(ctx, 200, ApiResponse.ok(data, message));
  }

  public static <T> void sendCreated(RoutingContext ctx, T data, String message) {
    send(ctx, 201, ApiResponse.ok(data, message));
  }

  public static void sendError(RoutingContext ctx, int statusCode, String message) {
    send(ctx, statusCode, ApiResponse.error(message));
  }

  private static <T> void send(RoutingContext ctx, int statusCode, ApiResponse<T> body) {
    if (ctx.response().ended()) {
      return;
    }
    ctx.response()
        .setStatusCode(statusCode)
        .putHeader(HttpHeaders.CONTENT_TYPE, APPLICATION_JSON)
        .end(Json.encode(body));
  }
}
