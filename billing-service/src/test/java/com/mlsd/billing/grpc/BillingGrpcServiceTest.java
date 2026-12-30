package com.mlsd.billing.grpc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;

import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;

@SpringBootTest
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class BillingGrpcServiceTest {

    @Autowired
    private GrpcServerRunner grpcServerRunner;

    @Test
    void grpcEndpointsHandleQuoteCreateAndCloseBooking() throws InterruptedException {
        ManagedChannel channel = ManagedChannelBuilder
                .forAddress("localhost", grpcServerRunner.getPort())
                .usePlaintext()
                .build();

        try {
            BillingGrpcGrpc.BillingGrpcBlockingStub stub = BillingGrpcGrpc.newBlockingStub(channel);

            QuoteResponse quote = stub.calculateQuote(QuoteRequest.newBuilder()
                    .setPlateNumber("CC-222-DD")
                    .setDailyPrice(130)
                    .setBeginDate("01/12/2026")
                    .setEndDate("07/12/2026")
                    .build());

            assertEquals(7, quote.getDays());
            assertEquals(10, quote.getDiscountPercent());
            assertEquals(819, quote.getTotalPrice());

            BookingResponse created = stub.createBooking(CreateBookingRequest.newBuilder()
                    .setPlateNumber("CC-222-DD")
                    .setBrand("Porsche")
                    .setModel("911 Carrera")
                    .setDailyPrice(130)
                    .setBeginDate("01/12/2026")
                    .setEndDate("07/12/2026")
                    .build());

            assertTrue(created.getId() > 0);
            assertEquals("ACTIVE", created.getStatus());
            assertEquals(819, created.getTotalPrice());

            BookingResponse closed = stub.closeBooking(CloseBookingRequest.newBuilder()
                    .setPlateNumber("CC-222-DD")
                    .build());

            assertEquals("CLOSED", closed.getStatus());
            assertEquals(created.getId(), closed.getId());
        } finally {
            channel.shutdownNow().awaitTermination(5, TimeUnit.SECONDS);
        }
    }
}
