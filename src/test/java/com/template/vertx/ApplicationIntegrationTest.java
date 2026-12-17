package com.template.vertx;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.template.vertx.config.EnvConfig;
import io.vertx.core.Vertx;
import io.vertx.core.json.JsonArray;
import io.vertx.core.json.JsonObject;
import io.vertx.ext.web.client.WebClient;
import io.vertx.ext.web.client.WebClientOptions;
import io.vertx.junit5.VertxExtension;
import io.vertx.junit5.VertxTestContext;
import java.io.IOException;
import java.net.ServerSocket;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(VertxExtension.class)
class ApplicationIntegrationTest {

  private int port;
  private WebClient client;

  @BeforeEach
  void setUp(Vertx vertx, VertxTestContext testContext) throws IOException {
    try (ServerSocket socket = new ServerSocket(0)) {
      this.port = socket.getLocalPort();
    }
    EnvConfig config =
        new EnvConfig(
            "test", port, "http://localhost:" + port, "/api", "/docs", List.of("*"), 100, 60);
    this.client =
        WebClient.create(
            vertx, new WebClientOptions().setDefaultHost("127.0.0.1").setDefaultPort(port));

    vertx.deployVerticle(new MainVerticle(config)).onComplete(testContext.succeedingThenComplete());
  }

  @AfterEach
  void tearDown() {
    if (client != null) {
      client.close();
    }
  }

  @Test
  void healthAndDocsEndpointsWork(VertxTestContext testContext) {
    client
        .get("/api/health")
        .send()
        .compose(healthRes -> {
          assertEquals(200, healthRes.statusCode());
          assertNotNull(healthRes.getHeader("X-Request-ID"));
          assertEquals("nosniff", healthRes.getHeader("X-Content-Type-Options"));
          JsonObject body = healthRes.bodyAsJsonObject();
          assertTrue(body.getBoolean("success"));
          assertEquals("UP", body.getJsonObject("data").getString("status"));
          return client.get("/docs-json").send();
        })
        .compose(specRes -> {
          assertEquals(200, specRes.statusCode());
          String specRaw = specRes.bodyAsString();
          assertFalse(specRaw.contains("app:///#/"));
          JsonObject spec = specRes.bodyAsJsonObject();
          assertEquals("3.1.0", spec.getString("openapi"));
          assertTrue(
              spec.getJsonObject("components")
                  .getJsonObject("securitySchemes")
                  .containsKey("BearerAuth"));
          return client.get("/docs/index.html").send();
        })
        .onComplete(
            testContext.succeeding(docsRes -> {
              assertEquals(200, docsRes.statusCode());
              assertTrue(docsRes.bodyAsString().contains("swagger-ui-bundle.js?v=5.36.0"));
              testContext.completeNow();
            }));
  }

  @Test
  void examplesCrudAndValidationWork(VertxTestContext testContext) {
    JsonObject invalidPayload = new JsonObject().put("description", "Missing required name");

    client
        .post("/api/examples")
        .sendJsonObject(invalidPayload)
        .compose(invalidRes -> {
          assertEquals(400, invalidRes.statusCode());
          assertFalse(invalidRes.bodyAsJsonObject().getBoolean("success"));
          return client
              .post("/api/examples")
              .sendJsonObject(
                  new JsonObject()
                      .put("name", "Test Item")
                      .put("description", "Created via test")
                      .put("completed", false));
        })
        .compose(createRes -> {
          assertEquals(201, createRes.statusCode());
          JsonObject created = createRes.bodyAsJsonObject().getJsonObject("data");
          String id = created.getString("id");
          assertNotNull(id);
          assertEquals("Test Item", created.getString("name"));
          return client.get("/api/examples/" + id).send().map(getRes -> new Object[] {id, getRes});
        })
        .compose(pair -> {
          String id = (String) pair[0];
          @SuppressWarnings("unchecked")
          var getRes = (io.vertx.ext.web.client.HttpResponse<io.vertx.core.buffer.Buffer>) pair[1];
          assertEquals(200, getRes.statusCode());
          return client
              .patch("/api/examples/" + id)
              .sendJsonObject(new JsonObject().put("completed", true))
              .map(patchRes -> new Object[] {id, patchRes});
        })
        .compose(pair -> {
          String id = (String) pair[0];
          @SuppressWarnings("unchecked")
          var patchRes =
              (io.vertx.ext.web.client.HttpResponse<io.vertx.core.buffer.Buffer>) pair[1];
          assertEquals(200, patchRes.statusCode());
          assertTrue(patchRes.bodyAsJsonObject().getJsonObject("data").getBoolean("completed"));
          return client.get("/api/examples").send().map(listRes -> new Object[] {id, listRes});
        })
        .compose(pair -> {
          String id = (String) pair[0];
          @SuppressWarnings("unchecked")
          var listRes = (io.vertx.ext.web.client.HttpResponse<io.vertx.core.buffer.Buffer>) pair[1];
          assertEquals(200, listRes.statusCode());
          JsonArray items = listRes.bodyAsJsonObject().getJsonArray("data");
          assertTrue(items.size() >= 2);
          return client.delete("/api/examples/" + id).send();
        })
        .onComplete(
            testContext.succeeding(deleteRes -> {
              assertEquals(200, deleteRes.statusCode());
              testContext.completeNow();
            }));
  }
}
