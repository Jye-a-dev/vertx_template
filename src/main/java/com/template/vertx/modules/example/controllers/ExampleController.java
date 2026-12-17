package com.template.vertx.modules.example.controllers;

import com.template.vertx.common.handler.JsonResponses;
import com.template.vertx.modules.example.dto.CreateExampleRequest;
import com.template.vertx.modules.example.dto.UpdateExampleRequest;
import com.template.vertx.modules.example.models.ExampleItem;
import com.template.vertx.modules.example.services.ExampleService;
import io.vertx.core.json.JsonObject;
import io.vertx.ext.web.RoutingContext;
import io.vertx.ext.web.openapi.router.RouterBuilder;
import io.vertx.openapi.validation.ValidatedRequest;
import java.util.List;

/** OpenAPI-backed HTTP controller for the {@code /examples} CRUD resource. */
public final class ExampleController {

  private final ExampleService exampleService;

  public ExampleController(ExampleService exampleService) {
    this.exampleService = exampleService;
  }

  public void registerRoutes(RouterBuilder routerBuilder) {
    routerBuilder.getRoute("listExamples").addHandler(this::listExamples);
    routerBuilder.getRoute("createExample").addHandler(this::createExample);
    routerBuilder.getRoute("getExampleById").addHandler(this::getExampleById);
    routerBuilder.getRoute("updateExample").addHandler(this::updateExample);
    routerBuilder.getRoute("deleteExample").addHandler(this::deleteExample);
  }

  private void listExamples(RoutingContext ctx) {
    List<ExampleItem> items = exampleService.findAll();
    JsonResponses.sendOk(ctx, items, "Example items retrieved successfully");
  }

  private void createExample(RoutingContext ctx) {
    ValidatedRequest validated = getValidatedRequest(ctx);
    CreateExampleRequest request =
        validated.getBody().getJsonObject().mapTo(CreateExampleRequest.class);
    ExampleItem created = exampleService.create(request);
    JsonResponses.sendCreated(ctx, created, "Example item created successfully");
  }

  private void getExampleById(RoutingContext ctx) {
    ValidatedRequest validated = getValidatedRequest(ctx);
    String id = validated.getPathParameters().get("id").getString();
    ExampleItem item = exampleService.findById(id);
    JsonResponses.sendOk(ctx, item, "Example item retrieved successfully");
  }

  private void updateExample(RoutingContext ctx) {
    ValidatedRequest validated = getValidatedRequest(ctx);
    String id = validated.getPathParameters().get("id").getString();
    JsonObject body = validated.getBody().getJsonObject();
    UpdateExampleRequest request = body.mapTo(UpdateExampleRequest.class);
    ExampleItem updated = exampleService.update(id, request, body.containsKey("description"));
    JsonResponses.sendOk(ctx, updated, "Example item updated successfully");
  }

  private void deleteExample(RoutingContext ctx) {
    ValidatedRequest validated = getValidatedRequest(ctx);
    String id = validated.getPathParameters().get("id").getString();
    exampleService.delete(id);
    JsonResponses.sendOk(ctx, null, "Example item deleted successfully");
  }

  private static ValidatedRequest getValidatedRequest(RoutingContext ctx) {
    return ctx.get(RouterBuilder.KEY_META_DATA_VALIDATED_REQUEST);
  }
}
