package com.mlsd.carrental.client;

public record RentalQuote(
        String plateNumber,
        int days,
        int dailyPrice,
        int discountPercent,
        int totalPrice,
        String via) {
}
