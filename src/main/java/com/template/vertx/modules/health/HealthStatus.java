package com.template.vertx.modules.health;

/**
 * Health check response payload.
 *
 * @param status service health status
 * @param environment active runtime environment
 * @param uptimeSeconds process uptime in seconds
 */
public record HealthStatus(String status, String environment, long uptimeSeconds) {}
