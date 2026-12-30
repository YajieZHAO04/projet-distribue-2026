package com.mlsd.billing.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;

import com.mlsd.billing.entity.Booking;
import com.mlsd.billing.repository.BookingRepository;

@SpringBootTest
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class PricingServiceTest {

    @Autowired
    private BookingRepository bookingRepository;

    @TempDir
    Path tempDir;

    @Test
    void calculateQuoteAppliesDiscountForLongRentals() {
        PricingService service = new PricingService(bookingRepository, tempDir.toString());

        PricingService.QuoteResult shortQuote = service.calculateQuote("AA-111-BB", 100, "01/12/2026", "05/12/2026");
        assertEquals(5, shortQuote.days());
        assertEquals(0, shortQuote.discountPercent());
        assertEquals(500, shortQuote.totalPrice());

        PricingService.QuoteResult longQuote = service.calculateQuote("AA-111-BB", 100, "2026-12-01", "2026-12-07");
        assertEquals(7, longQuote.days());
        assertEquals(10, longQuote.discountPercent());
        assertEquals(630, longQuote.totalPrice());

        assertThrows(IllegalArgumentException.class,
                () -> service.calculateQuote("AA-111-BB", 100, "10/12/2026", "05/12/2026"));
    }

    @Test
    void createAndCloseBookingPersistsToDbAndWritesReceiptFile() {
        PricingService service = new PricingService(bookingRepository, tempDir.toString());

        Booking created = service.createBooking("AA-111-BB", "Ferrari", "Roma", 150, "01/12/2026", "03/12/2026");
        assertEquals("ACTIVE", created.getStatus());
        assertEquals(3, created.getDays());
        assertEquals(450, created.getTotalPrice());
        assertTrue(Files.exists(tempDir.resolve(created.getReceiptFile())));

        Booking closed = service.closeActiveBooking("AA-111-BB").orElseThrow();
        assertEquals("CLOSED", closed.getStatus());
        assertEquals(1, service.listReceiptFiles().size());
    }
}
