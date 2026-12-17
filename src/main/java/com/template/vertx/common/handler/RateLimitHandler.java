package com.template.vertx.common.handler;

import io.vertx.core.Handler;
import io.vertx.ext.web.RoutingContext;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Lightweight in-memory fixed-window rate limiter keyed by client IP address. Intended for single
 * instance protection; replace with Redis-backed limiting for clustered deployments.
 */
public final class RateLimitHandler implements Handler<RoutingContext> {

  private static final int MAX_TRACKED_CLIENTS = 10_000;

  private final int maxRequests;
  private final long windowMillis;
  private final ConcurrentHashMap<String, WindowCounter> counters = new ConcurrentHashMap<>();

  public RateLimitHandler(int maxRequests, int windowSeconds) {
    this.maxRequests = maxRequests;
    this.windowMillis = windowSeconds * 1000L;
  }

  @Override
  public void handle(RoutingContext ctx) {
    long now = System.currentTimeMillis();
    if (counters.size() > MAX_TRACKED_CLIENTS) {
      counters
          .entrySet()
          .removeIf(entry -> now - entry.getValue().windowStartMillis >= windowMillis);
    }

    String clientKey = resolveClientIp(ctx);
    WindowCounter counter =
        counters.compute(
            clientKey,
            (k, existing) -> {
              if (existing == null || now - existing.windowStartMillis >= windowMillis) {
                return new WindowCounter(now);
              }
              return existing;
            });

    int current = counter.count.incrementAndGet();
    int remaining = Math.max(0, maxRequests - current);
    long resetSeconds = Math.max(1L, ((counter.windowStartMillis + windowMillis) - now) / 1000L);

    ctx.response()
        .putHeader("X-RateLimit-Limit", String.valueOf(maxRequests))
        .putHeader("X-RateLimit-Remaining", String.valueOf(remaining))
        .putHeader("X-RateLimit-Reset", String.valueOf(resetSeconds));

    if (current > maxRequests) {
      ctx.response().putHeader("Retry-After", String.valueOf(resetSeconds));
      JsonResponses.sendError(ctx, 429, "Too many requests. Please try again later.");
      return;
    }

    ctx.next();
  }

  private static String resolveClientIp(RoutingContext ctx) {
    String forwarded = ctx.request().getHeader("X-Forwarded-For");
    if (forwarded != null && !forwarded.isBlank()) {
      int comma = forwarded.indexOf(',');
      return (comma > 0 ? forwarded.substring(0, comma) : forwarded).trim();
    }
    if (ctx.request().remoteAddress() != null) {
      return ctx.request().remoteAddress().hostAddress();
    }
    return "unknown";
  }

  private static final class WindowCounter {
    final long windowStartMillis;
    final AtomicInteger count = new AtomicInteger(0);

    WindowCounter(long windowStartMillis) {
      this.windowStartMillis = windowStartMillis;
    }
  }
}
