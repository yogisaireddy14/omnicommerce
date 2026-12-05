package com.omnicommerce.inventoryservice;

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
  private static final Map<String, Reservation> RESERVATIONS = new ConcurrentHashMap<>();
  public static void main(String[] args) { SpringApplication.run(Application.class, args); }
  @GetMapping("/health") public Map<String, Object> health() { return Map.of("service", "inventory-service", "status", "UP"); }
  @GetMapping("/api/v1/inventory/{id}") public Map<String, Object> get(@PathVariable String id) { return Map.of("service", "inventory-service", "id", id, "status", "FOUND"); }

  @PostMapping("/api/v1/inventory/reservations")
  public Reservation reserve(@RequestBody ReserveRequest request) {
    if (request.reservationId() == null || request.orderId() == null || request.productId() == null || request.quantity() <= 0 || request.ttlSeconds() <= 0)
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "reservationId, orderId, productId, positive quantity and ttlSeconds are required");
    Reservation reservation = new Reservation(request.reservationId(), request.orderId(), request.productId(), request.quantity(), Instant.now().plusSeconds(request.ttlSeconds()), "RESERVED");
    RESERVATIONS.put(reservation.reservationId(), reservation);
    return reservation;
  }

  @GetMapping("/api/v1/inventory/reservations/{id}")
  public Reservation getReservation(@PathVariable String id) {
    Reservation r = requireReservation(id);
    return refreshExpiry(r);
  }

  @PostMapping("/api/v1/inventory/reservations/{id}/expire")
  public Reservation expire(@PathVariable String id) {
    Reservation r = requireReservation(id);
    Reservation expired = new Reservation(r.reservationId(), r.orderId(), r.productId(), r.quantity(), r.expiresAt(), "EXPIRED");
    RESERVATIONS.put(id, expired);
    return expired;
  }

  private Reservation requireReservation(String id) {
    Reservation r = RESERVATIONS.get(id);
    if (r == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Reservation not found");
    return r;
  }
  private Reservation refreshExpiry(Reservation r) {
    if (!"EXPIRED".equals(r.status()) && !r.expiresAt().isAfter(Instant.now())) {
      r = new Reservation(r.reservationId(), r.orderId(), r.productId(), r.quantity(), r.expiresAt(), "EXPIRED");
      RESERVATIONS.put(r.reservationId(), r);
    }
    return r;
  }
  public record ReserveRequest(String reservationId, String orderId, String productId, int quantity, long ttlSeconds) {}
  public record Reservation(String reservationId, String orderId, String productId, int quantity, Instant expiresAt, String status) {}
}
