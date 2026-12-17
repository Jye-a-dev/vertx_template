package com.template.vertx.common.exception;

/** Exception representing an HTTP 404 Not Found error. */
public class NotFoundException extends ApiException {

  public NotFoundException(String message) {
    super(404, message);
  }
}
