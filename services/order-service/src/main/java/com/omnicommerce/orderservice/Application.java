package com.omnicommerce.orderservice;

import java.math.BigDecimal;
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
    if (request.customerId() == null || request.customerId().isBlank() || request.fraudAssessment() == null)
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "customerId and fraudAssessment are required");
    FraudAssessment fraud = request.fraudAssessment();
    if (fraud.riskScore() < 0 || fraud.riskScore() > 100 || fraud.decision() == null)
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "fraudAssessment must contain riskScore 0-100 and decision");
    String status = switch (fraud.decision()) {
      case "BLOCK" -> "FRAUD_BLOCKED";
      case "REVIEW" -> "FRAUD_REVIEW_REQUIRED";
      case "APPROVE" -> "CONFIRMED";
      default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown fraud decision");
    };
    String id = request.orderId() == null || request.orderId().isBlank() ? UUID.randomUUID().toString() : request.orderId();
    Order order = new Order(id, request.customerId(), request.amount(), status, fraud);
    ORDERS.put(id, order);
    return order;
  }
  public record FraudAssessment(int riskScore, String riskLevel, String decision, Object reasons, String modelVersion) {}
  public record CreateOrder(String orderId, String customerId, BigDecimal amount, FraudAssessment fraudAssessment) {}
  public record Order(String orderId, String customerId, BigDecimal amount, String status, FraudAssessment fraudAssessment) {}
}
