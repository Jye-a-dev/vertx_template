package com.template.vertx.common.handler;

import io.vertx.core.Handler;
import io.vertx.ext.web.RoutingContext;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;

/**
 * Propagates or generates {@code X-Request-ID} and emits structured access logs with request timing
 * and MDC metadata.
 */
public final class RequestIdHandler implements Handler<RoutingContext> {

  public static final String HEADER_REQUEST_ID = "X-Request-ID";
  public static final String CONTEXT_KEY_REQUEST_ID = "requestId";

  private static final Logger LOG = LoggerFactory.getLogger(RequestIdHandler.class);
  private static final int MAX_HEADER_LENGTH = 128;

  @Override
  public void handle(RoutingContext ctx) {
    long startNanos = System.nanoTime();
    String incoming = ctx.request().getHeader(HEADER_REQUEST_ID);
    String requestId =
        (incoming != null && !incoming.isBlank() && incoming.length() <= MAX_HEADER_LENGTH)
            ? incoming.trim()
            : UUID.randomUUID().toString();

    ctx.put(CONTEXT_KEY_REQUEST_ID, requestId);
    ctx.response().putHeader(HEADER_REQUEST_ID, requestId);

    ctx.addEndHandler(done -> {
      long durationMs = (System.nanoTime() - startNanos) / 1_000_000L;
      int status = ctx.response().getStatusCode();
      MDC.put("requestId", requestId);
      MDC.put("method", ctx.request().method().name());
      MDC.put("path", ctx.request().path());
      MDC.put("status", String.valueOf(status));
      MDC.put("durationMs", String.valueOf(durationMs));
      try {
        if (status >= 500) {
          LOG.error("HTTP request failed");
        } else if (status >= 400) {
          LOG.warn("HTTP request rejected");
        } else {
          LOG.info("HTTP request completed");
        }
      } finally {
        MDC.remove("requestId");
        MDC.remove("method");
        MDC.remove("path");
        MDC.remove("status");
        MDC.remove("durationMs");
      }
    });

    ctx.next();
  }
}
