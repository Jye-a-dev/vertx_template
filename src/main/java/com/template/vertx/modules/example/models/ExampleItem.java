package com.template.vertx.modules.example.models;

import java.time.Instant;

/**
 * Domain model representing an example resource item.
 *
 * @param id unique identifier (UUID string)
 * @param name display name
 * @param description optional details
 * @param completed completion flag
 * @param createdAt creation timestamp in UTC
 * @param updatedAt last update timestamp in UTC
 */
public record ExampleItem(
    String id,
    String name,
    String description,
    boolean completed,
    Instant createdAt,
    Instant updatedAt) {}
