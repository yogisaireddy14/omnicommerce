package com.omnicommerce.pricingservice;

import java.math.BigDecimal;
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
  private static final Map<String, Price> PRICES = new ConcurrentHashMap<>();
  static {
    PRICES.put("SKU-1001", new Price("SKU-1001", new BigDecimal("1299.99"), 2, "INR"));
    PRICES.put("SKU-1002", new Price("SKU-1002", new BigDecimal("2499.00"), 1, "INR"));
  }

  public static void main(String[] args) { SpringApplication.run(Application.class, args); }
  @GetMapping("/health") public Map<String, Object> health() { return Map.of("service", "pricing-service", "status", "UP"); }

  @GetMapping("/api/v1/pricing/{productId}")
  public Price get(@PathVariable String productId) {
    Price price = PRICES.get(productId);
    if (price == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Price not found");
    return price;
  }

  @PostMapping("/api/v1/pricing")
  public Price upsert(@RequestBody Price request) {
    if (request.productId() == null || request.productId().isBlank() || request.amount() == null || request.amount().signum() < 0)
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "productId and non-negative amount are required");
    Price current = PRICES.get(request.productId());
    long version = current == null ? Math.max(1, request.priceVersion()) : Math.max(current.priceVersion() + 1, request.priceVersion());
    Price updated = new Price(request.productId(), request.amount(), version, request.currency() == null ? "INR" : request.currency());
    PRICES.put(updated.productId(), updated);
    return updated;
  }

  public record Price(String productId, BigDecimal amount, long priceVersion, String currency) {}
}
