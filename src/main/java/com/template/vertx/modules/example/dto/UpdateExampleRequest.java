package com.template.vertx.modules.example.dto;

/**
 * Request DTO for partially updating an example item (validated by OpenAPI 3.1 contract).
 *
 * @param name optional updated name
 * @param description optional updated description (or explicit null to clear)
 * @param completed optional updated completion status
 */
public record UpdateExampleRequest(String name, String description, Boolean completed) {}
