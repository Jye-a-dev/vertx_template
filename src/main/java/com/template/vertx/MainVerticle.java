package com.template.vertx;

import com.template.vertx.common.handler.CorsSetup;
import com.template.vertx.common.handler.GlobalErrorHandler;
import com.template.vertx.common.handler.JsonResponses;
import com.template.vertx.common.handler.RateLimitHandler;
import com.template.vertx.common.handler.RequestIdHandler;
import com.template.vertx.common.handler.SecurityHeadersHandler;
import com.template.vertx.common.openapi.OpenApiSetup;
import com.template.vertx.config.EnvConfig;
import com.template.vertx.config.JsonConfig;
import com.template.vertx.modules.example.controllers.ExampleController;
import com.template.vertx.modules.example.services.ExampleService;
import com.template.vertx.modules.health.HealthController;
import io.vertx.core.Future;
import io.vertx.core.VerticleBase;
import io.vertx.core.http.HttpServer;
import io.vertx.core.http.HttpServerOptions;
import io.vertx.ext.web.Router;
import io.vertx.ext.web.handler.BodyHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Main HTTP Verticle wiring global middleware, OpenAPI 3.1 routes, Swagger UI, and server
 * lifecycle.
 */
public final class MainVerticle extends VerticleBase {

  private static final Logger LOG = LoggerFactory.getLogger(MainVerticle.class);
  private static final long MAX_BODY_BYTES = 1_048_576L;

  private final EnvConfig config;
  private HttpServer server;

  public MainVerticle(EnvConfig config) {
    this.config = config;
  }

  @Override
  public Future<?> start() {
    JsonConfig.configure();

    GlobalErrorHandler errorHandler = new GlobalErrorHandler(config.isProduction());
    HealthController healthController = new HealthController(config);
    ExampleController exampleController = new ExampleController(new ExampleService());

    return OpenApiSetup.loadContract(vertx, config)
        .compose(contract -> {
          Router mainRouter = Router.router(vertx);

          mainRouter.route().handler(new RequestIdHandler());
          mainRouter
              .route()
              .handler(new SecurityHeadersHandler(config.swaggerPath(), config.isProduction()));
          mainRouter.route().handler(CorsSetup.create(config));
          mainRouter
              .route()
              .handler(
                  new RateLimitHandler(
                      config.rateLimitMaxRequests(), config.rateLimitWindowSeconds()));
          mainRouter.route().handler(BodyHandler.create().setBodyLimit(MAX_BODY_BYTES));

          OpenApiSetup.mountSwaggerUi(mainRouter, contract, config);

          Router apiRouter =
              OpenApiSetup.buildApiRouter(
                  vertx,
                  contract,
                  errorHandler,
                  routerBuilder -> {
                    healthController.registerRoutes(routerBuilder);
                    exampleController.registerRoutes(routerBuilder);
                  });

          mainRouter.route(config.apiPrefix() + "/*").subRouter(apiRouter);

          mainRouter
              .route()
              .last()
              .handler(ctx -> JsonResponses.sendError(ctx, 404, "Route not found"));

          mainRouter.route().failureHandler(errorHandler::handle);

          HttpServerOptions options =
              new HttpServerOptions().setHost("0.0.0.0").setPort(config.port());

          return vertx
              .createHttpServer(options)
              .requestHandler(mainRouter)
              .listen()
              .onSuccess(http -> {
                this.server = http;
                LOG.info(
                    "Server started on 0.0.0.0:{} (env={}, apiPrefix={}, swagger={})",
                    http.actualPort(),
                    config.appEnv(),
                    config.apiPrefix(),
                    config.swaggerPath());
              });
        });
  }

  @Override
  public Future<?> stop() {
    if (server == null) {
      return Future.succeededFuture();
    }
    return server.close();
  }
}
