package com.template.vertx;

import com.template.vertx.config.EnvConfig;
import io.vertx.core.Vertx;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Application bootstrap entrypoint. */
public final class Application {

  private static final Logger LOG = LoggerFactory.getLogger(Application.class);

  private Application() {}

  public static void main(String[] args) {
    EnvConfig config = EnvConfig.load();
    Vertx vertx = Vertx.vertx();

    Runtime.getRuntime()
        .addShutdownHook(
            new Thread(
                () -> {
                  LOG.info("Shutting down Vert.x application");
                  vertx.close().toCompletionStage().toCompletableFuture().join();
                },
                "vertx-shutdown-hook"));

    vertx
        .deployVerticle(new MainVerticle(config))
        .onFailure(err -> {
          LOG.error("Failed to start application", err);
          vertx.close().onComplete(ignored -> System.exit(1));
        });
  }
}
