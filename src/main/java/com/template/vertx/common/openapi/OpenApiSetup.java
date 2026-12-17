package com.template.vertx.common.openapi;

import com.template.vertx.common.handler.GlobalErrorHandler;
import com.template.vertx.config.EnvConfig;
import io.vertx.core.Future;
import io.vertx.core.Vertx;
import io.vertx.core.http.HttpHeaders;
import io.vertx.core.json.JsonArray;
import io.vertx.core.json.JsonObject;
import io.vertx.ext.web.Router;
import io.vertx.ext.web.handler.StaticHandler;
import io.vertx.ext.web.openapi.router.OpenAPIRoute;
import io.vertx.ext.web.openapi.router.RequestExtractor;
import io.vertx.ext.web.openapi.router.RouterBuilder;
import io.vertx.openapi.contract.OpenAPIContract;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.function.Consumer;
import org.yaml.snakeyaml.Yaml;

/**
 * Loads the OpenAPI 3.1 contract, configures {@link RouterBuilder} validation, serves {@code
 * /docs-json}, and mounts Swagger UI assets from the {@code swagger-ui-dist} WebJar.
 */
public final class OpenApiSetup {

  private static final String OPENAPI_RESOURCE = "openapi.yaml";
  private static final String SWAGGER_WEBJAR_ROOT =
      "META-INF/resources/webjars/swagger-ui-dist/5.36.0";

  private OpenApiSetup() {}

  /** Loads the OpenAPI 3.1 contract and aligns server base URL with {@code API_PREFIX}. */
  public static Future<OpenAPIContract> loadContract(Vertx vertx, EnvConfig config) {
    JsonObject contractJson = readOpenApiSpecAsJson(config.apiPrefix());
    return OpenAPIContract.from(vertx, contractJson);
  }

  /** Builds the contract-validated API sub-router and attaches route handlers. */
  public static Router buildApiRouter(
      Vertx vertx,
      OpenAPIContract contract,
      GlobalErrorHandler errorHandler,
      Consumer<RouterBuilder> routeRegistrar) {
    RouterBuilder routerBuilder =
        RouterBuilder.create(vertx, contract, RequestExtractor.withBodyHandler());

    // BearerAuth is documented in OpenAPI 3.1 so Swagger Authorize works immediately.
    // Disable enforcement per-route until a real JWTAuthHandler is wired via
    // routerBuilder.security().
    for (OpenAPIRoute route : routerBuilder.getRoutes()) {
      route.setDoSecurity(false);
    }

    routeRegistrar.accept(routerBuilder);

    Router apiRouter = routerBuilder.createRouter();
    apiRouter.route().failureHandler(errorHandler::handle);
    return apiRouter;
  }

  /** Mounts {@code /docs-json} and Swagger UI static & initializer routes on the main router. */
  public static void mountSwaggerUi(Router mainRouter, OpenAPIContract contract, EnvConfig config) {
    String swaggerPath = config.swaggerPath();
    String docsJsonPath = config.docsJsonPath();
    String encodedSpec = readOpenApiSpecAsJson(config.apiPrefix()).encodePrettily();

    mainRouter
        .get(docsJsonPath)
        .handler(ctx ->
            ctx.response()
                .putHeader(HttpHeaders.CONTENT_TYPE, "application/json; charset=utf-8")
                .putHeader(HttpHeaders.CACHE_CONTROL, "no-store")
                .end(encodedSpec));

    String initializerJs = buildSwaggerInitializerJs(docsJsonPath);
    mainRouter
        .get(swaggerPath + "/swagger-initializer.js")
        .handler(ctx ->
            ctx.response()
                .putHeader(HttpHeaders.CONTENT_TYPE, "application/javascript; charset=utf-8")
                .putHeader(HttpHeaders.CACHE_CONTROL, "no-store")
                .end(initializerJs));

    String indexHtml = buildSwaggerIndexHtml(swaggerPath);
    mainRouter
        .get(swaggerPath)
        .handler(ctx ->
            ctx.response()
                .putHeader(HttpHeaders.CONTENT_TYPE, "text/html; charset=utf-8")
                .putHeader(HttpHeaders.CACHE_CONTROL, "no-store")
                .end(indexHtml));
    mainRouter
        .get(swaggerPath + "/")
        .handler(ctx ->
            ctx.response()
                .putHeader(HttpHeaders.CONTENT_TYPE, "text/html; charset=utf-8")
                .putHeader(HttpHeaders.CACHE_CONTROL, "no-store")
                .end(indexHtml));
    mainRouter
        .get(swaggerPath + "/index.html")
        .handler(ctx ->
            ctx.response()
                .putHeader(HttpHeaders.CONTENT_TYPE, "text/html; charset=utf-8")
                .putHeader(HttpHeaders.CACHE_CONTROL, "no-store")
                .end(indexHtml));

    StaticHandler swaggerStatic =
        StaticHandler.create(SWAGGER_WEBJAR_ROOT).setCachingEnabled(config.isProduction());
    mainRouter.get(swaggerPath + "/*").handler(swaggerStatic);
  }

  private static JsonObject readOpenApiSpecAsJson(String apiPrefix) {
    try (InputStream is =
        OpenApiSetup.class.getClassLoader().getResourceAsStream(OPENAPI_RESOURCE)) {
      if (is == null) {
        throw new IllegalStateException("OpenAPI specification not found: " + OPENAPI_RESOURCE);
      }
      String yamlContent = new String(is.readAllBytes(), StandardCharsets.UTF_8);
      Yaml yaml = new Yaml();
      Map<String, Object> loaded = yaml.load(yamlContent);
      JsonObject spec = new JsonObject(loaded);
      spec.put(
          "servers",
          new JsonArray()
              .add(new JsonObject().put("url", apiPrefix).put("description", "API Base Path")));
      return spec;
    } catch (IOException ex) {
      throw new IllegalStateException("Failed to read " + OPENAPI_RESOURCE, ex);
    }
  }

  private static String buildSwaggerInitializerJs(String docsJsonPath) {
    return """
    window.onload = function() {
      window.ui = SwaggerUIBundle({
        url: "%s",
        dom_id: '#swagger-ui',
        deepLinking: true,
        persistAuthorization: true,
        presets: [
          SwaggerUIBundle.presets.apis,
          SwaggerUIStandalonePreset
        ],
        plugins: [
          SwaggerUIBundle.plugins.DownloadUrl
        ],
        layout: "StandaloneLayout"
      });
    };
    """
        .formatted(docsJsonPath);
  }

  private static String buildSwaggerIndexHtml(String swaggerPath) {
    String baseHref = swaggerPath.endsWith("/") ? swaggerPath : swaggerPath + "/";
    return """
    <!DOCTYPE html>
    <html lang="en">
      <head>
        <meta charset="UTF-8" />
        <title>Vert.x 5 Template API - Swagger UI</title>
        <base href="%s" />
        <link rel="stylesheet" type="text/css" href="./swagger-ui.css?v=5.36.0" />
        <link rel="stylesheet" type="text/css" href="./index.css?v=5.36.0" />
        <link rel="icon" type="image/png" href="./favicon-32x32.png" sizes="32x32" />
        <link rel="icon" type="image/png" href="./favicon-16x16.png" sizes="16x16" />
      </head>
      <body>
        <div id="swagger-ui"></div>
        <script src="./swagger-ui-bundle.js?v=5.36.0" charset="UTF-8"></script>
        <script src="./swagger-ui-standalone-preset.js?v=5.36.0" charset="UTF-8"></script>
        <script src="./swagger-initializer.js?v=5.36.0" charset="UTF-8"></script>
      </body>
    </html>
    """
        .formatted(baseHref);
  }
}
