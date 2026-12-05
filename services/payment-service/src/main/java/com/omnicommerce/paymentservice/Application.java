package com.omnicommerce.paymentservice;

import java.math.BigDecimal;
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
    if (request.paymentId() == null || request.orderId() == null || request.fraudAssessment() == null)
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "paymentId, orderId and fraudAssessment are required");
    FraudAssessment fraud = request.fraudAssessment();
    if (fraud.riskScore() < 0 || fraud.riskScore() > 100 || fraud.decision() == null)
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid fraud assessment");
    if ("BLOCK".equals(fraud.decision()))
      throw new ResponseStatusException(HttpStatus.FORBIDDEN, "FRAUD_BLOCKED: payment authorization denied");
    if ("REVIEW".equals(fraud.decision()))
      throw new ResponseStatusException(HttpStatus.CONFLICT, "FRAUD_REVIEW_REQUIRED: payment is on hold");
    if (!"APPROVE".equals(fraud.decision()))
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported fraud decision");
    Payment payment = new Payment(request.paymentId(), request.orderId(), request.amount(), "AUTHORIZED", fraud.riskScore(), Instant.now());
    PAYMENTS.put(payment.paymentId(), payment);
    return payment;
  }
  public record FraudAssessment(int riskScore, String riskLevel, String decision, Object reasons, String modelVersion) {}
  public record AuthorizeRequest(String paymentId, String orderId, BigDecimal amount, FraudAssessment fraudAssessment) {}
  public record Payment(String paymentId, String orderId, BigDecimal amount, String status, int fraudRiskScore, Instant authorizedAt) {}
}
