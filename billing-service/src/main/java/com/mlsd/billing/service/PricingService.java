package com.mlsd.billing.service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mlsd.billing.entity.Booking;
import com.mlsd.billing.repository.BookingRepository;

@Service
public class PricingService {

    private static final Logger log = LoggerFactory.getLogger(PricingService.class);

    private static final List<DateTimeFormatter> SUPPORTED_FORMATS = List.of(
            DateTimeFormatter.ofPattern("d/M/yyyy"),
            DateTimeFormatter.ISO_LOCAL_DATE
    );

    public record QuoteResult(String plateNumber, int days, int dailyPrice, int discountPercent, int totalPrice) {
    }

    private final BookingRepository bookingRepository;
    private final Path receiptsDir;

    public PricingService(
            BookingRepository bookingRepository,
            @Value("${billing.receipts-dir:./data/receipts}") String receiptsDir) {
        this.bookingRepository = bookingRepository;
        this.receiptsDir = Path.of(receiptsDir);
    }

    public QuoteResult calculateQuote(String plateNumber, int dailyPrice, String beginDate, String endDate) {
        if (dailyPrice <= 0) {
            throw new IllegalArgumentException("Daily price must be greater than 0");
        }

        int days = computeRentalDays(beginDate, endDate);
        // 10% discount for rentals of 7 days or more
        int discountPercent = days >= 7 ? 10 : 0;
        int rawTotal = days * dailyPrice;
        int totalPrice = Math.round(rawTotal * (100 - discountPercent) / 100.0f);

        return new QuoteResult(
                plateNumber != null ? plateNumber.trim() : "",
                days,
                dailyPrice,
                discountPercent,
                totalPrice
        );
    }

    @Transactional
    public Booking createBooking(String plateNumber, String brand, String model,
                                 int dailyPrice, String beginDate, String endDate) {
        if (plateNumber == null || plateNumber.isBlank()) {
            throw new IllegalArgumentException("Plate number is required");
        }
        String cleanPlate = plateNumber.trim();
        String cleanBrand = (brand == null || brand.isBlank()) ? "Unknown" : brand.trim();
        String cleanModel = model != null ? model.trim() : "";

        QuoteResult quote = calculateQuote(cleanPlate, dailyPrice, beginDate, endDate);

        Booking booking = new Booking(
                cleanPlate,
                cleanBrand,
                cleanModel,
                beginDate != null ? beginDate.trim() : "",
                endDate != null ? endDate.trim() : "",
                quote.days(),
                quote.dailyPrice(),
                quote.discountPercent(),
                quote.totalPrice(),
                "ACTIVE",
                null
        );

        Booking saved = bookingRepository.save(booking);
        String receiptName = writeReceiptFile(saved);
        if (receiptName != null) {
            saved.setReceiptFile(receiptName);
            saved = bookingRepository.save(saved);
        }
        return saved;
    }

    @Transactional
    public Optional<Booking> closeActiveBooking(String plateNumber) {
        if (plateNumber == null || plateNumber.isBlank()) {
            return Optional.empty();
        }
        Optional<Booking> active = bookingRepository
                .findFirstByPlateNumberAndStatusOrderByIdDesc(plateNumber.trim(), "ACTIVE");
        if (active.isEmpty()) {
            return Optional.empty();
        }
        Booking booking = active.get();
        booking.setStatus("CLOSED");
        Booking saved = bookingRepository.save(booking);
        writeReceiptFile(saved);
        return Optional.of(saved);
    }

    @Transactional
    public Optional<Booking> closeBookingById(Long id) {
        Optional<Booking> found = bookingRepository.findById(id);
        if (found.isEmpty()) {
            return Optional.empty();
        }
        Booking booking = found.get();
        booking.setStatus("CLOSED");
        Booking saved = bookingRepository.save(booking);
        writeReceiptFile(saved);
        return Optional.of(saved);
    }

    public List<Booking> listBookings(String plateNumber, String status) {
        if (plateNumber != null && !plateNumber.isBlank()) {
            return bookingRepository.findByPlateNumberOrderByIdDesc(plateNumber.trim());
        }
        if (status != null && !status.isBlank()) {
            return bookingRepository.findByStatusOrderByIdDesc(status.trim().toUpperCase());
        }
        return bookingRepository.findAllByOrderByIdDesc();
    }

    public Optional<Booking> getBooking(Long id) {
        return bookingRepository.findById(id);
    }

    public List<String> listReceiptFiles() {
        if (!Files.exists(receiptsDir)) {
            return Collections.emptyList();
        }
        try (Stream<Path> files = Files.list(receiptsDir)) {
            return files
                    .filter(Files::isRegularFile)
                    .map(p -> p.getFileName().toString())
                    .sorted()
                    .toList();
        } catch (IOException e) {
            log.warn("Failed to list receipts in {}: {}", receiptsDir, e.getMessage());
            return Collections.emptyList();
        }
    }

    private int computeRentalDays(String beginDate, String endDate) {
        if ((beginDate == null || beginDate.isBlank()) && (endDate == null || endDate.isBlank())) {
            return 1;
        }
        if (beginDate == null || beginDate.isBlank() || endDate == null || endDate.isBlank()) {
            throw new IllegalArgumentException("Both beginDate and endDate must be provided");
        }

        LocalDate start = parseDate(beginDate.trim());
        LocalDate end = parseDate(endDate.trim());
        if (start == null || end == null || end.isBefore(start)) {
            throw new IllegalArgumentException("Invalid dates (expected dd/MM/yyyy or yyyy-MM-dd, end >= begin)");
        }
        return (int) ChronoUnit.DAYS.between(start, end) + 1;
    }

    private static LocalDate parseDate(String value) {
        for (DateTimeFormatter formatter : SUPPORTED_FORMATS) {
            try {
                return LocalDate.parse(value, formatter);
            } catch (DateTimeParseException ignored) {
            }
        }
        return null;
    }

    private String writeReceiptFile(Booking booking) {
        String safePlate = booking.getPlateNumber().replaceAll("[^a-zA-Z0-9_-]", "_");
        String fileName = "booking-" + booking.getId() + "-" + safePlate + ".txt";
        try {
            Files.createDirectories(receiptsDir);
            String content = """
                    Booking ID   : %d
                    Plate Number : %s
                    Vehicle      : %s %s
                    Period       : %s -> %s (%d days)
                    Daily Price  : %d EUR
                    Discount     : %d%%
                    Total Price  : %d EUR
                    Status       : %s
                    """.formatted(
                    booking.getId(),
                    booking.getPlateNumber(),
                    booking.getBrand(),
                    booking.getModel(),
                    booking.getBeginDate(),
                    booking.getEndDate(),
                    booking.getDays(),
                    booking.getDailyPrice(),
                    booking.getDiscountPercent(),
                    booking.getTotalPrice(),
                    booking.getStatus()
            );
            Files.writeString(receiptsDir.resolve(fileName), content, StandardCharsets.UTF_8);
            return fileName;
        } catch (IOException e) {
            log.warn("Failed to write receipt file: {}", e.getMessage());
            return null;
        }
    }
}
