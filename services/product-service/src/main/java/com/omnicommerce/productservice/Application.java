package com.omnicommerce.productservice;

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
  private static final Map<String, Product> PRODUCTS = new ConcurrentHashMap<>();
  static {
    PRODUCTS.put("SKU-1001", new Product("SKU-1001", "Wireless Headphones", new BigDecimal("1299.99"), 2));
    PRODUCTS.put("SKU-1002", new Product("SKU-1002", "Mechanical Keyboard", new BigDecimal("2499.00"), 1));
  }

  public static void main(String[] args) { SpringApplication.run(Application.class, args); }

  @GetMapping("/health")
  public Map<String, Object> health() { return Map.of("service", "product-service", "status", "UP"); }

  @GetMapping("/api/v1/product/{id}")
  public Product get(@PathVariable String id) {
    Product product = PRODUCTS.get(id);
    if (product == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found");
    return product;
  }

  @PostMapping("/api/v1/product")
  public Product create(@RequestBody ProductRequest request) {
    if (request.id() == null || request.id().isBlank() || request.price() == null || request.price().signum() < 0)
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "id and non-negative price are required");
    Product product = new Product(request.id(), request.name(), request.price(), 1);
    PRODUCTS.put(product.id(), product);
    return product;
  }

  @PutMapping("/api/v1/product/{id}/price")
  public Product changePrice(@PathVariable String id, @RequestBody PriceChange request) {
    Product current = PRODUCTS.get(id);
    if (current == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found");
    if (request.price() == null || request.price().signum() < 0)
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "price must be non-negative");
    Product updated = new Product(id, current.name(), request.price(), current.priceVersion() + 1);
    PRODUCTS.put(id, updated);
    return updated;
  }

  public record Product(String id, String name, BigDecimal price, long priceVersion) {}
  public record ProductRequest(String id, String name, BigDecimal price) {}
  public record PriceChange(BigDecimal price) {}
}
