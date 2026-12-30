package com.mlsd.carrental.service;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mlsd.carrental.client.BillingClient;
import com.mlsd.carrental.client.RentalQuote;
import com.mlsd.carrental.entity.Car;
import com.mlsd.carrental.repository.CarRepository;
import com.mlsd.carrental.web.Dates;

import jakarta.annotation.PostConstruct;

@Service
public class RentalService {

    private final CarRepository carRepository;
    private final BillingClient billingClient;

    public RentalService(CarRepository carRepository, BillingClient billingClient) {
        this.carRepository = carRepository;
        this.billingClient = billingClient;
    }

    @PostConstruct
    void initSampleCarsIfEmpty() {
        if (carRepository.count() == 0) {
            carRepository.save(new Car("AA-111-BB", "Ferrari", "Roma", 150));
            carRepository.save(new Car("CC-222-DD", "Porsche", "911 Carrera", 130));
            carRepository.save(new Car("EE-333-FF", "Tesla", "Model 3", 80));
            carRepository.save(new Car("GG-444-HH", "Peugeot", "3008", 60));
        }
    }

    public List<Car> getAllCars() {
        return getCars(null, null);
    }

    public List<Car> getCars(Boolean available, String query) {
        String keyword = (query == null || query.isBlank())
                ? null
                : query.trim().toLowerCase(Locale.ROOT);

        return carRepository.findAllByOrderByPlateNumberAsc().stream()
                .filter(car -> available == null || car.isRented() != available)
                .filter(car -> matchesQuery(car, keyword))
                .toList();
    }

    public Optional<Car> getCarByPlate(String plateNumber) {
        if (plateNumber == null) {
            return Optional.empty();
        }
        return carRepository.findById(plateNumber.trim());
    }

    @Transactional
    public boolean addCar(Car car) {
        String plate = car.getPlateNumber().trim();
        if (carRepository.existsById(plate)) {
            return false;
        }
        Car normalized = new Car(
                plate,
                car.getBrand().trim(),
                car.getModel() != null ? car.getModel().trim() : "",
                car.getPrice()
        );
        carRepository.save(normalized);
        return true;
    }

    @Transactional
    public boolean rentCar(String plateNumber, Dates dates) {
        Optional<Car> found = getCarByPlate(plateNumber);
        if (found.isEmpty()) {
            return false;
        }
        Car car = found.get();
        if (car.isRented()) {
            return false;
        }
        car.setRented(true);
        car.setDates(dates);
        carRepository.save(car);

        billingClient.recordBooking(car, dates);
        return true;
    }

    @Transactional
    public boolean returnCar(String plateNumber) {
        Optional<Car> found = getCarByPlate(plateNumber);
        if (found.isEmpty()) {
            return false;
        }
        Car car = found.get();
        if (!car.isRented()) {
            return false;
        }
        car.setRented(false);
        car.setDates(null);
        carRepository.save(car);

        billingClient.closeBooking(car.getPlateNumber());
        return true;
    }

    @Transactional
    public boolean deleteCar(String plateNumber) {
        Optional<Car> found = getCarByPlate(plateNumber);
        if (found.isEmpty()) {
            return false;
        }
        Car car = found.get();
        if (car.isRented()) {
            return false;
        }
        carRepository.delete(car);
        return true;
    }

    public Optional<RentalQuote> quoteCar(String plateNumber, Dates dates) {
        return getCarByPlate(plateNumber)
                .map(car -> billingClient.calculateQuote(car, dates));
    }

    public List<Map<String, Object>> getAllBookings() {
        return billingClient.fetchBookings();
    }

    public boolean isBillingServiceUp() {
        return billingClient.isBillingReachable();
    }

    private boolean matchesQuery(Car car, String keyword) {
        if (keyword == null) {
            return true;
        }
        return car.getPlateNumber().toLowerCase(Locale.ROOT).contains(keyword)
                || car.getBrand().toLowerCase(Locale.ROOT).contains(keyword)
                || car.getModel().toLowerCase(Locale.ROOT).contains(keyword);
    }
}
