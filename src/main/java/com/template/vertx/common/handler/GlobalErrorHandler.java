package com.template.vertx.common.handler;

import com.template.vertx.common.exception.ApiException;
import io.vertx.core.json.DecodeException;
import io.vertx.ext.web.RoutingContext;
import io.vertx.ext.web.handler.HttpException;
import io.vertx.openapi.validation.ValidatorException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;

/** Global Vert.x failure handler translating exceptions into standard JSON {@code ApiResponse}. */
public final class GlobalErrorHandler {

  private static final Logger LOG = LoggerFactory.getLogger(GlobalErrorHandler.class);

  private final boolean isProduction;

  public GlobalErrorHandler(boolean isProduction) {
    this.isProduction = isProduction;
  }

  public void handle(RoutingContext ctx) {
    if (ctx.response().ended()) {
      return;
    }

    Throwable failure = ctx.failure();
    String requestId = ctx.get(RequestIdHandler.CONTEXT_KEY_REQUEST_ID);

    int statusCode;
    String message;

    if (failure instanceof ApiException apiEx) {
      statusCode = apiEx.statusCode();
      message = apiEx.getMessage();
    } else if (failure instanceof ValidatorException valEx) {
      statusCode = 400;
      message = sanitizeMessage(valEx.getMessage(), "Request validation failed");
    } else if (failure instanceof DecodeException) {
      statusCode = 400;
      message = "Malformed JSON request body";
    } else if (failure instanceof HttpException httpEx) {
      statusCode = httpEx.getStatusCode();
      Throwable cause = httpEx.getCause();
      if (cause instanceof ValidatorException valEx) {
        message = sanitizeMessage(valEx.getMessage(), "Request validation failed");
      } else {
        message = sanitizeMessage(httpEx.getPayload(), defaultMessageForStatus(statusCode));
      }
    } else if (failure != null) {
      statusCode = ctx.statusCode() >= 400 ? ctx.statusCode() : 500;
      message =
          (statusCode >= 500 && isProduction)
              ? "Internal server error"
              : sanitizeMessage(failure.getMessage(), defaultMessageForStatus(statusCode));
    } else {
      statusCode = ctx.statusCode() >= 400 ? ctx.statusCode() : 500;
      message = defaultMessageForStatus(statusCode);
    }

    if (statusCode >= 500 && failure != null) {
      if (requestId != null) {
        MDC.put("requestId", requestId);
      }
      try {
        LOG.error("Unhandled exception during request processing", failure);
      } finally {
        MDC.remove("requestId");
      }
    }

    JsonResponses.sendError(ctx, statusCode, message);
  }

  private static String sanitizeMessage(String candidate, String fallback) {
    return (candidate != null && !candidate.isBlank()) ? candidate : fallback;
  }

  private static String defaultMessageForStatus(int statusCode) {
    return switch (statusCode) {
      case 400 -> "Bad request";
      case 401 -> "Unauthorized";
      case 403 -> "Forbidden";
      case 404 -> "Resource not found";
      case 405 -> "Method not allowed";
      case 413 -> "Request payload too large";
      case 415 -> "Unsupported media type";
      case 429 -> "Too many requests";
      default -> "Internal server error";
    };
  }
}
