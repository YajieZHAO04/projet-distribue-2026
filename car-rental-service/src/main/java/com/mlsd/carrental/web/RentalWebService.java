package com.mlsd.carrental.web;

import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.mlsd.carrental.entity.Car;
import com.mlsd.carrental.service.RentalService;

@RestController
@RequestMapping("/cars")
public class RentalWebService {

    @Autowired
    private RentalService rentalService;

    @GetMapping
    public ResponseEntity<List<Car>> getAllCars(
            @RequestParam(name = "available", required = false) Boolean available) {
        if (Boolean.TRUE.equals(available)) {
            return ResponseEntity.ok(rentalService.getUnrentedCars());
        }
        return ResponseEntity.ok(rentalService.getAllCars());
    }

    @GetMapping("/{plateNumber}")
    public ResponseEntity<Car> getCarByPlate(@PathVariable String plateNumber) {
        Optional<Car> car = rentalService.getCarByPlate(plateNumber);
        if (car.isPresent()) {
            return ResponseEntity.ok(car.get());
        }
        return ResponseEntity.notFound().build();
    }

    @PutMapping("/{plateNumber}")
    public ResponseEntity<?> updateCarRentalStatus(
            @PathVariable String plateNumber,
            @RequestParam(name = "rent", required = false) Boolean rent,
            @RequestBody(required = false) Dates dates) {

        Optional<Car> car = rentalService.getCarByPlate(plateNumber);
        if (car.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        if (rent != null && rent) {
            if (rentalService.rentCar(plateNumber, dates)) {
                return ResponseEntity.ok(car.get());
            }
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body("Car " + plateNumber + " is already rented");
        } else if (rent != null) {
            if (rentalService.returnCar(plateNumber)) {
                return ResponseEntity.ok(car.get());
            }
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body("Car " + plateNumber + " is not rented");
        }

        return ResponseEntity.badRequest().body("Missing required query parameter: rent");
    }
}
