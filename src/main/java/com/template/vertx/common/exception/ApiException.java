package com.template.vertx.common.exception;

/** Base application exception carrying an HTTP status code for uniform error responses. */
public class ApiException extends RuntimeException {

  private final int statusCode;

  public ApiException(int statusCode, String message) {
    super(message);
    this.statusCode = statusCode;
  }

  public int statusCode() {
    return statusCode;
  }
}
