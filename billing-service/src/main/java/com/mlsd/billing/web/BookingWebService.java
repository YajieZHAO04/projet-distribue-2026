package com.mlsd.billing.web;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.mlsd.billing.entity.Booking;
import com.mlsd.billing.service.PricingService;

@RestController
@RequestMapping("/bookings")
public class BookingWebService {

    private final PricingService pricingService;

    public BookingWebService(PricingService pricingService) {
        this.pricingService = pricingService;
    }

    @GetMapping
    public ResponseEntity<List<Booking>> listBookings(
            @RequestParam(name = "plateNumber", required = false) String plateNumber,
            @RequestParam(name = "status", required = false) String status) {
        return ResponseEntity.ok(pricingService.listBookings(plateNumber, status));
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getBooking(@PathVariable Long id) {
        Optional<Booking> booking = pricingService.getBooking(id);
        if (booking.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", "Booking not found: " + id));
        }
        return ResponseEntity.ok(booking.get());
    }

    @GetMapping("/quote")
    public ResponseEntity<?> calculateQuote(
            @RequestParam(name = "plateNumber", defaultValue = "") String plateNumber,
            @RequestParam(name = "dailyPrice") int dailyPrice,
            @RequestParam(name = "begin", required = false) String begin,
            @RequestParam(name = "end", required = false) String end) {
        try {
            PricingService.QuoteResult quote = pricingService.calculateQuote(plateNumber, dailyPrice, begin, end);
            return ResponseEntity.ok(quote);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping
    public ResponseEntity<?> createBooking(@RequestBody BookingRequest request) {
        if (request == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "Request body is required"));
        }
        try {
            Booking created = pricingService.createBooking(
                    request.plateNumber(),
                    request.brand(),
                    request.model(),
                    request.dailyPrice(),
                    request.beginDate(),
                    request.endDate()
            );
            return ResponseEntity.status(HttpStatus.CREATED).body(created);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PutMapping("/{id}/close")
    public ResponseEntity<?> closeBooking(@PathVariable Long id) {
        Optional<Booking> closed = pricingService.closeBookingById(id);
        if (closed.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", "Booking not found: " + id));
        }
        return ResponseEntity.ok(closed.get());
    }

    @PutMapping("/car/{plateNumber}/close")
    public ResponseEntity<?> closeActiveCarBooking(@PathVariable String plateNumber) {
        Optional<Booking> closed = pricingService.closeActiveBooking(plateNumber);
        if (closed.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", "No active booking for car: " + plateNumber));
        }
        return ResponseEntity.ok(closed.get());
    }

    @GetMapping("/receipts")
    public ResponseEntity<Map<String, Object>> listReceipts() {
        List<String> files = pricingService.listReceiptFiles();
        return ResponseEntity.ok(Map.of("count", files.size(), "files", files));
    }

    public record BookingRequest(
            String plateNumber,
            String brand,
            String model,
            int dailyPrice,
            String beginDate,
            String endDate) {
    }
}
