package com.omnicommerce.orderservice;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;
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
  @PostMapping("/api/v1/order") public Order create(@RequestBody CreateOrder request) {
    if (request.customerId() == null || request.customerId().isBlank() || request.items() == null || request.items().isEmpty())
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "customerId and at least one item are required");
    BigDecimal total = BigDecimal.ZERO;
    for (OrderItem item : request.items()) {
      if (item.productId() == null || item.quantity() <= 0 || item.unitPrice() == null || item.priceVersion() <= 0)
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Each item requires productId, positive quantity, unitPrice and priceVersion");
      total = total.add(item.unitPrice().multiply(BigDecimal.valueOf(item.quantity())));
    }
    String id = UUID.randomUUID().toString();
    Order order = new Order(id, request.customerId(), request.items(), total, "CREATED");
    ORDERS.put(id, order);
    return order;
  }
  public record OrderItem(String productId, int quantity, BigDecimal unitPrice, long priceVersion) {}
  public record CreateOrder(String customerId, List<OrderItem> items) {}
  public record Order(String id, String customerId, List<OrderItem> items, BigDecimal total, String status) {}
}
