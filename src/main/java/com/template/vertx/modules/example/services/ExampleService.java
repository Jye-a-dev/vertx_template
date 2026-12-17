package com.template.vertx.modules.example.services;

import com.template.vertx.common.exception.NotFoundException;
import com.template.vertx.modules.example.dto.CreateExampleRequest;
import com.template.vertx.modules.example.dto.UpdateExampleRequest;
import com.template.vertx.modules.example.models.ExampleItem;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Thread-safe in-memory service managing {@link ExampleItem} CRUD operations. */
public final class ExampleService {

  private final Map<String, ExampleItem> store = new ConcurrentHashMap<>();

  public ExampleService() {
    seedInitialItem();
  }

  public List<ExampleItem> findAll() {
    return store.values().stream().sorted(Comparator.comparing(ExampleItem::createdAt)).toList();
  }

  public ExampleItem findById(String id) {
    ExampleItem item = store.get(id);
    if (item == null) {
      throw new NotFoundException("Example item not found: " + id);
    }
    return item;
  }

  public ExampleItem create(CreateExampleRequest request) {
    Instant now = Instant.now();
    String id = UUID.randomUUID().toString();
    boolean completed = Boolean.TRUE.equals(request.completed());
    ExampleItem created =
        new ExampleItem(id, request.name(), request.description(), completed, now, now);
    store.put(id, created);
    return created;
  }

  public ExampleItem update(
      String id, UpdateExampleRequest request, boolean descriptionExplicitlyProvided) {
    ExampleItem updated =
        store.computeIfPresent(
            id,
            (key, existing) -> {
              String nextName = request.name() != null ? request.name() : existing.name();
              String nextDescription =
                  descriptionExplicitlyProvided ? request.description() : existing.description();
              boolean nextCompleted =
                  request.completed() != null ? request.completed() : existing.completed();
              return new ExampleItem(
                  existing.id(),
                  nextName,
                  nextDescription,
                  nextCompleted,
                  existing.createdAt(),
                  Instant.now());
            });
    if (updated == null) {
      throw new NotFoundException("Example item not found: " + id);
    }
    return updated;
  }

  public void delete(String id) {
    ExampleItem removed = store.remove(id);
    if (removed == null) {
      throw new NotFoundException("Example item not found: " + id);
    }
  }

  private void seedInitialItem() {
    Instant now = Instant.now();
    String id = UUID.randomUUID().toString();
    store.put(
        id,
        new ExampleItem(
            id,
            "Sample Vert.x 5 Item",
            "Pre-seeded example item validated by OpenAPI 3.1",
            false,
            now,
            now));
  }
}
