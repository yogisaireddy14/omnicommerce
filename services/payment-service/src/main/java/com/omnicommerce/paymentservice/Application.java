package com.omnicommerce.paymentservice;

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
  private static final Map<String, Payment> PAYMENTS = new ConcurrentHashMap<>();
  public static void main(String[] args) { SpringApplication.run(Application.class, args); }
  @GetMapping("/health") public Map<String, Object> health() { return Map.of("service", "payment-service", "status", "UP"); }
  @GetMapping("/api/v1/payment/{id}") public Payment get(@PathVariable String id) {
    Payment payment = PAYMENTS.get(id);
    if (payment == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Payment not found");
    return payment;
  }
  @PostMapping("/api/v1/payment/authorize") public Payment authorize(@RequestBody AuthorizeRequest request) {
    if (request.paymentId() == null || request.orderId() == null || request.reservationId() == null || request.reservationExpiresAt() == null)
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "paymentId, orderId, reservationId and reservationExpiresAt are required");
    if (!request.reservationExpiresAt().isAfter(Instant.now()))
      throw new ResponseStatusException(HttpStatus.CONFLICT, "RESERVATION_EXPIRED: payment cannot be authorized");
    Payment payment = new Payment(request.paymentId(), request.orderId(), request.reservationId(), "AUTHORIZED", Instant.now());
    PAYMENTS.put(payment.paymentId(), payment);
    return payment;
  }
  public record AuthorizeRequest(String paymentId, String orderId, String reservationId, Instant reservationExpiresAt) {}
  public record Payment(String paymentId, String orderId, String reservationId, String status, Instant authorizedAt) {}
}
