package com.template.vertx.common.dto;

import java.time.Instant;

/**
 * Standard JSON envelope returned by all API endpoints.
 *
 * @param success whether the request succeeded
 * @param data response payload (nullable on errors or deletions)
 * @param message human-readable summary
 * @param timestamp UTC response timestamp
 * @param <T> payload type
 */
public record ApiResponse<T>(boolean success, T data, String message, Instant timestamp) {

  public static <T> ApiResponse<T> ok(T data, String message) {
    return new ApiResponse<>(true, data, message, Instant.now());
  }

  public static <T> ApiResponse<T> ok(String message) {
    return new ApiResponse<>(true, null, message, Instant.now());
  }

  public static <T> ApiResponse<T> error(String message) {
    return new ApiResponse<>(false, null, message, Instant.now());
  }
}
