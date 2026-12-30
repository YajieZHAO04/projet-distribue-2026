package com.mlsd.billing.web;

import java.util.List;
import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mlsd.billing.grpc.GrpcServerRunner;

@RestController
public class HealthWebService {

    private final GrpcServerRunner grpcServerRunner;

    public HealthWebService(GrpcServerRunner grpcServerRunner) {
        this.grpcServerRunner = grpcServerRunner;
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        return Map.of(
                "status", "UP",
                "service", "billing-service",
                "grpcPort", grpcServerRunner.getPort(),
                "grpcRunning", grpcServerRunner.isRunning()
        );
    }

    @GetMapping("/api/info")
    public Map<String, Object> info() {
        return Map.of(
                "service", "billing-service",
                "status", "UP",
                "protocols", List.of("REST", "gRPC"),
                "endpoints", List.of(
                        "GET /health",
                        "GET /bookings",
                        "GET /bookings/{id}",
                        "GET /bookings/quote?plateNumber=...&dailyPrice=...&begin=...&end=...",
                        "POST /bookings",
                        "PUT /bookings/{id}/close",
                        "PUT /bookings/car/{plateNumber}/close",
                        "GET /bookings/receipts"
                )
        );
    }
}
