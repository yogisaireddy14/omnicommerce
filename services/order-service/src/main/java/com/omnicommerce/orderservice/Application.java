package com.omnicommerce.orderservice;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@SpringBootApplication
@RestController
public class Application {
  private static final Map<String, Order> ORDERS = new ConcurrentHashMap<>();
  public static void main(String[] args) { SpringApplication.run(Application.class, args); }
  @GetMapping("/health") public Map<String, Object> health() { return Map.of("service", "order-service", "status", "UP"); }
  @GetMapping("/api/v1/order/{id}") public Order get(@PathVariable String id) {
    Order order = ORDERS.get(id);
    if (order == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found");
    return order;
  }
  @PostMapping("/api/v1/order/{id}/reservation") public Order attachReservation(@PathVariable String id, @RequestBody ReservationRequest request) {
    Order current = ORDERS.get(id);
    if (current == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found");
    if (request.reservationId() == null || request.expiresAt() == null || !request.expiresAt().isAfter(Instant.now()))
      throw new ResponseStatusException(HttpStatus.CONFLICT, "Reservation is missing or already expired");
    Order updated = new Order(id, current.status(), request.reservationId(), request.expiresAt());
    ORDERS.put(id, updated);
    return updated;
  }
  @PostMapping("/api/v1/order") public Order create(@RequestBody CreateOrder request) {
    if (request.orderId() == null || request.orderId().isBlank()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "orderId is required");
    Order order = new Order(request.orderId(), "CREATED", null, null);
    ORDERS.put(order.orderId(), order);
    return order;
  }
  public record CreateOrder(String orderId) {}
  public record ReservationRequest(String reservationId, Instant expiresAt) {}
  public record Order(String orderId, String status, String reservationId, Instant reservationExpiresAt) {}
}
