package com.mlsd.billing.grpc;

import java.util.Optional;

import org.springframework.stereotype.Service;

import com.mlsd.billing.entity.Booking;
import com.mlsd.billing.service.PricingService;

import io.grpc.Status;
import io.grpc.stub.StreamObserver;

@Service
public class BillingGrpcService extends BillingGrpcGrpc.BillingGrpcImplBase {

    private final PricingService pricingService;

    public BillingGrpcService(PricingService pricingService) {
        this.pricingService = pricingService;
    }

    @Override
    public void calculateQuote(QuoteRequest request, StreamObserver<QuoteResponse> responseObserver) {
        try {
            PricingService.QuoteResult quote = pricingService.calculateQuote(
                    request.getPlateNumber(),
                    request.getDailyPrice(),
                    request.getBeginDate(),
                    request.getEndDate()
            );

            QuoteResponse response = QuoteResponse.newBuilder()
                    .setPlateNumber(quote.plateNumber())
                    .setDays(quote.days())
                    .setDailyPrice(quote.dailyPrice())
                    .setDiscountPercent(quote.discountPercent())
                    .setTotalPrice(quote.totalPrice())
                    .build();

            responseObserver.onNext(response);
            responseObserver.onCompleted();
        } catch (IllegalArgumentException e) {
            responseObserver.onError(Status.INVALID_ARGUMENT.withDescription(e.getMessage()).asRuntimeException());
        }
    }

    @Override
    public void createBooking(CreateBookingRequest request, StreamObserver<BookingResponse> responseObserver) {
        try {
            Booking booking = pricingService.createBooking(
                    request.getPlateNumber(),
                    request.getBrand(),
                    request.getModel(),
                    request.getDailyPrice(),
                    request.getBeginDate(),
                    request.getEndDate()
            );

            responseObserver.onNext(toProto(booking));
            responseObserver.onCompleted();
        } catch (IllegalArgumentException e) {
            responseObserver.onError(Status.INVALID_ARGUMENT.withDescription(e.getMessage()).asRuntimeException());
        }
    }

    @Override
    public void closeBooking(CloseBookingRequest request, StreamObserver<BookingResponse> responseObserver) {
        Optional<Booking> closed = pricingService.closeActiveBooking(request.getPlateNumber());
        if (closed.isEmpty()) {
            responseObserver.onError(
                    Status.NOT_FOUND
                            .withDescription("No active booking for plate: " + request.getPlateNumber())
                            .asRuntimeException()
            );
            return;
        }
        responseObserver.onNext(toProto(closed.get()));
        responseObserver.onCompleted();
    }

    private static BookingResponse toProto(Booking booking) {
        return BookingResponse.newBuilder()
                .setId(booking.getId() != null ? booking.getId() : 0L)
                .setPlateNumber(nullToEmpty(booking.getPlateNumber()))
                .setBrand(nullToEmpty(booking.getBrand()))
                .setModel(nullToEmpty(booking.getModel()))
                .setBeginDate(nullToEmpty(booking.getBeginDate()))
                .setEndDate(nullToEmpty(booking.getEndDate()))
                .setDays(booking.getDays())
                .setDailyPrice(booking.getDailyPrice())
                .setDiscountPercent(booking.getDiscountPercent())
                .setTotalPrice(booking.getTotalPrice())
                .setStatus(nullToEmpty(booking.getStatus()))
                .setReceiptFile(nullToEmpty(booking.getReceiptFile()))
                .build();
    }

    private static String nullToEmpty(String value) {
        return value != null ? value : "";
    }
}
