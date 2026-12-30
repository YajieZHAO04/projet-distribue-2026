package com.mlsd.carrental.client;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import com.mlsd.billing.grpc.BillingGrpcGrpc;
import com.mlsd.billing.grpc.CloseBookingRequest;
import com.mlsd.billing.grpc.CreateBookingRequest;
import com.mlsd.billing.grpc.QuoteRequest;
import com.mlsd.billing.grpc.QuoteResponse;
import com.mlsd.carrental.entity.Car;
import com.mlsd.carrental.web.Dates;

import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import jakarta.annotation.PreDestroy;

@Component
public class BillingClient {

    private static final Logger log = LoggerFactory.getLogger(BillingClient.class);

    private final boolean enabled;
    private final String grpcHost;
    private final int grpcPort;
    private final String httpUrl;
    private final RestClient restClient;
    private ManagedChannel channel;

    public BillingClient(
            @Value("${billing.client.enabled:true}") boolean enabled,
            @Value("${billing.grpc.host:localhost}") String grpcHost,
            @Value("${billing.grpc.port:9090}") int grpcPort,
            @Value("${billing.http.url:http://localhost:8081}") String httpUrl) {
        this.enabled = enabled;
        this.grpcHost = grpcHost;
        this.grpcPort = grpcPort;
        this.httpUrl = httpUrl;

        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(1500);
        factory.setReadTimeout(2000);
        this.restClient = RestClient.builder()
                .baseUrl(httpUrl)
                .requestFactory(factory)
                .build();
    }

    public RentalQuote calculateQuote(Car car, Dates dates) {
        String begin = dates != null && dates.getBegin() != null ? dates.getBegin() : "";
        String end = dates != null && dates.getEnd() != null ? dates.getEnd() : "";

        if (enabled) {
            // Try gRPC first, fall back to REST if unreachable
            try {
                BillingGrpcGrpc.BillingGrpcBlockingStub stub = getStub()
                        .withDeadlineAfter(2, TimeUnit.SECONDS);
                QuoteResponse resp = stub.calculateQuote(QuoteRequest.newBuilder()
                        .setPlateNumber(car.getPlateNumber())
                        .setDailyPrice(car.getPrice())
                        .setBeginDate(begin)
                        .setEndDate(end)
                        .build());
                return new RentalQuote(
                        resp.getPlateNumber(),
                        resp.getDays(),
                        resp.getDailyPrice(),
                        resp.getDiscountPercent(),
                        resp.getTotalPrice(),
                        "gRPC"
                );
            } catch (Exception e) {
                log.debug("gRPC quote failed ({}:{}): {}", grpcHost, grpcPort, e.getMessage());
            }

            try {
                Map<String, Object> resp = restClient.get()
                        .uri(uriBuilder -> uriBuilder
                                .path("/bookings/quote")
                                .queryParam("plateNumber", car.getPlateNumber())
                                .queryParam("dailyPrice", car.getPrice())
                                .queryParam("begin", begin)
                                .queryParam("end", end)
                                .build())
                        .retrieve()
                        .body(new ParameterizedTypeReference<>() {
                        });
                if (resp != null) {
                    return new RentalQuote(
                            String.valueOf(resp.getOrDefault("plateNumber", car.getPlateNumber())),
                            toInt(resp.get("days"), 1),
                            toInt(resp.get("dailyPrice"), car.getPrice()),
                            toInt(resp.get("discountPercent"), 0),
                            toInt(resp.get("totalPrice"), car.getPrice()),
                            "REST"
                    );
                }
            } catch (Exception e) {
                log.debug("REST quote failed ({}): {}", httpUrl, e.getMessage());
            }
        }

        // Local fallback when billing-service is offline
        int days = (dates != null && dates.isValid()) ? dates.daysInclusive() : 1;
        int discount = days >= 7 ? 10 : 0;
        int total = Math.round(days * car.getPrice() * (100 - discount) / 100.0f);
        return new RentalQuote(car.getPlateNumber(), days, car.getPrice(), discount, total, "local-fallback");
    }

    public void recordBooking(Car car, Dates dates) {
        if (!enabled) {
            return;
        }
        String begin = dates != null && dates.getBegin() != null ? dates.getBegin() : "";
        String end = dates != null && dates.getEnd() != null ? dates.getEnd() : "";
        try {
            getStub().withDeadlineAfter(2, TimeUnit.SECONDS)
                    .createBooking(CreateBookingRequest.newBuilder()
                            .setPlateNumber(car.getPlateNumber())
                            .setBrand(car.getBrand())
                            .setModel(car.getModel() != null ? car.getModel() : "")
                            .setDailyPrice(car.getPrice())
                            .setBeginDate(begin)
                            .setEndDate(end)
                            .build());
        } catch (Exception e) {
            log.warn("Failed to record booking in billing-service: {}", e.getMessage());
        }
    }

    public void closeBooking(String plateNumber) {
        if (!enabled) {
            return;
        }
        try {
            getStub().withDeadlineAfter(2, TimeUnit.SECONDS)
                    .closeBooking(CloseBookingRequest.newBuilder()
                            .setPlateNumber(plateNumber)
                            .build());
        } catch (Exception e) {
            log.warn("Failed to close booking in billing-service: {}", e.getMessage());
        }
    }

    public List<Map<String, Object>> fetchBookings() {
        if (!enabled) {
            return Collections.emptyList();
        }
        try {
            List<Map<String, Object>> list = restClient.get()
                    .uri("/bookings")
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {
                    });
            return list != null ? list : Collections.emptyList();
        } catch (Exception e) {
            log.debug("Failed to fetch bookings from billing-service: {}", e.getMessage());
            return Collections.emptyList();
        }
    }

    public boolean isBillingReachable() {
        if (!enabled) {
            return false;
        }
        try {
            Map<String, Object> body = restClient.get()
                    .uri("/health")
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {
                    });
            return body != null && "UP".equals(body.get("status"));
        } catch (Exception e) {
            return false;
        }
    }

    private synchronized BillingGrpcGrpc.BillingGrpcBlockingStub getStub() {
        if (channel == null || channel.isShutdown()) {
            channel = ManagedChannelBuilder.forAddress(grpcHost, grpcPort)
                    .usePlaintext()
                    .build();
        }
        return BillingGrpcGrpc.newBlockingStub(channel);
    }

    private static int toInt(Object val, int fallback) {
        if (val instanceof Number n) {
            return n.intValue();
        }
        return fallback;
    }

    @PreDestroy
    public void shutdown() {
        if (channel != null) {
            channel.shutdownNow();
        }
    }
}
