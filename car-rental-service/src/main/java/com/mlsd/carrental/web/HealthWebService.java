package com.mlsd.carrental.web;

import java.util.List;
import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mlsd.carrental.service.RentalService;

@RestController
public class HealthWebService {

    private final RentalService rentalService;

    public HealthWebService(RentalService rentalService) {
        this.rentalService = rentalService;
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        return Map.of(
                "status", "UP",
                "service", "car-rental-service",
                "billingService", rentalService.isBillingServiceUp() ? "UP" : "OFFLINE"
        );
    }

    @GetMapping("/api/info")
    public Map<String, Object> info() {
        return Map.of(
                "service", "car-rental-service",
                "status", "UP",
                "billingService", rentalService.isBillingServiceUp() ? "UP" : "OFFLINE",
                "endpoints", List.of(
                        "GET /health",
                        "GET /cars",
                        "GET /cars?available=true",
                        "GET /cars/{plateNumber}",
                        "GET /cars/{plateNumber}/quote?begin=...&end=...",
                        "GET /cars/bookings",
                        "POST /cars",
                        "PUT /cars/{plateNumber}?rent=true",
                        "PUT /cars/{plateNumber}?rent=false",
                        "DELETE /cars/{plateNumber}"
                )
        );
    }
}
