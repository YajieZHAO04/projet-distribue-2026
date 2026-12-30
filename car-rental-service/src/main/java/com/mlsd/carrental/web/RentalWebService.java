package com.mlsd.carrental.web;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.mlsd.carrental.client.RentalQuote;
import com.mlsd.carrental.entity.Car;
import com.mlsd.carrental.service.RentalService;

@RestController
@RequestMapping("/cars")
public class RentalWebService {

    private final RentalService rentalService;

    public RentalWebService(RentalService rentalService) {
        this.rentalService = rentalService;
    }

    @GetMapping
    public ResponseEntity<List<Car>> getAllCars(
            @RequestParam(name = "available", required = false) Boolean available,
            @RequestParam(name = "q", required = false) String query) {
        return ResponseEntity.ok(rentalService.getCars(available, query));
    }

    @GetMapping("/bookings")
    public ResponseEntity<Map<String, Object>> getBookings() {
        boolean billingUp = rentalService.isBillingServiceUp();
        List<Map<String, Object>> bookings = billingUp ? rentalService.getAllBookings() : List.of();
        return ResponseEntity.ok(Map.of(
                "billingServiceUp", billingUp,
                "bookings", bookings
        ));
    }

    @GetMapping("/{plateNumber}")
    public ResponseEntity<?> getCarByPlate(@PathVariable String plateNumber) {
        Optional<Car> car = rentalService.getCarByPlate(plateNumber);
        if (car.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", "Car not found: " + plateNumber));
        }
        return ResponseEntity.ok(car.get());
    }

    @GetMapping("/{plateNumber}/quote")
    public ResponseEntity<?> quoteCar(
            @PathVariable String plateNumber,
            @RequestParam(name = "begin", required = false) String begin,
            @RequestParam(name = "end", required = false) String end) {

        Dates dates = null;
        if ((begin != null && !begin.isBlank()) || (end != null && !end.isBlank())) {
            dates = new Dates(begin, end);
            if (!dates.isValid()) {
                return ResponseEntity.badRequest()
                        .body(Map.of("error", "Invalid rental dates (expected dd/MM/yyyy or yyyy-MM-dd, end >= begin)"));
            }
        }

        Optional<RentalQuote> quote = rentalService.quoteCar(plateNumber, dates);
        if (quote.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", "Car not found: " + plateNumber));
        }
        return ResponseEntity.ok(quote.get());
    }

    @PostMapping
    public ResponseEntity<?> addCar(@RequestBody Car car) {
        if (car == null || car.getPlateNumber() == null || car.getPlateNumber().isBlank()) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Plate number is required"));
        }
        if (car.getBrand() == null || car.getBrand().isBlank()) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Brand is required"));
        }
        if (car.getPrice() <= 0) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Daily price must be greater than 0"));
        }

        if (!rentalService.addCar(car)) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("error", "Car already exists: " + car.getPlateNumber().trim()));
        }

        Car created = rentalService.getCarByPlate(car.getPlateNumber()).orElseThrow();
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/{plateNumber}")
    public ResponseEntity<?> updateCarRentalStatus(
            @PathVariable String plateNumber,
            @RequestParam(name = "rent", required = false) Boolean rent,
            @RequestBody(required = false) Dates dates) {

        if (rent == null) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Query parameter 'rent' (true or false) is required"));
        }

        Optional<Car> car = rentalService.getCarByPlate(plateNumber);
        if (car.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", "Car not found: " + plateNumber));
        }

        if (rent) {
            if (dates != null && !dates.isValid()) {
                return ResponseEntity.badRequest()
                        .body(Map.of("error", "Invalid rental dates (expected dd/MM/yyyy or yyyy-MM-dd, end >= begin)"));
            }
            if (!rentalService.rentCar(plateNumber, dates)) {
                return ResponseEntity.status(HttpStatus.CONFLICT)
                        .body(Map.of("error", "Car " + plateNumber + " is already rented"));
            }
            return ResponseEntity.ok(rentalService.getCarByPlate(plateNumber).orElseThrow());
        }

        if (!rentalService.returnCar(plateNumber)) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("error", "Car " + plateNumber + " is not currently rented"));
        }
        return ResponseEntity.ok(rentalService.getCarByPlate(plateNumber).orElseThrow());
    }

    @DeleteMapping("/{plateNumber}")
    public ResponseEntity<?> deleteCar(@PathVariable String plateNumber) {
        Optional<Car> car = rentalService.getCarByPlate(plateNumber);
        if (car.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", "Car not found: " + plateNumber));
        }
        if (!rentalService.deleteCar(plateNumber)) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("error", "Cannot delete a rented car: " + plateNumber));
        }
        return ResponseEntity.noContent().build();
    }
}
