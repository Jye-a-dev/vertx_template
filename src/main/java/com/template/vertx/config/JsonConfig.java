package com.template.vertx.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import io.vertx.core.json.jackson.DatabindCodec;

/** Configures Vert.x Jackson ObjectMapper for Java records and ISO-8601 {@code java.time} types. */
public final class JsonConfig {

  private static volatile boolean configured = false;

  private JsonConfig() {}

  /**
   * Registers {@link JavaTimeModule} and disables numeric timestamps on the shared codec mapper.
   */
  public static void configure() {
    if (configured) {
      return;
    }
    synchronized (JsonConfig.class) {
      if (configured) {
        return;
      }
      ObjectMapper mapper = DatabindCodec.mapper();
      mapper.registerModule(new JavaTimeModule());
      mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
      configured = true;
    }
  }
}
