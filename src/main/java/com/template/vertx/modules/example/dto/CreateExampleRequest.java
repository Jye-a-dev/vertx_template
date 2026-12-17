package com.template.vertx.modules.example.dto;

/**
 * Request DTO for creating a new example item (validated by OpenAPI 3.1 contract).
 *
 * @param name required item name
 * @param description optional description
 * @param completed optional completion flag (defaults to false)
 */
public record CreateExampleRequest(String name, String description, Boolean completed) {}
