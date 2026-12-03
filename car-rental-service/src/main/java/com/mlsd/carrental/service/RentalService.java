package com.mlsd.carrental.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;

import com.mlsd.carrental.entity.Car;
import com.mlsd.carrental.web.Dates;

@Service
public class RentalService {

    private final List<Car> cars = new ArrayList<>();

    public RentalService() {
        cars.add(new Car("AA-111-BB", "Ferrari", "Roma", 150));
        cars.add(new Car("CC-222-DD", "Porsche", "911 Carrera", 130));
        cars.add(new Car("EE-333-FF", "Tesla", "Model 3", 80));
        cars.add(new Car("GG-444-HH", "Peugeot", "3008", 60));
    }

    public List<Car> getAllCars() {
        return new ArrayList<>(cars);
    }

    public List<Car> getUnrentedCars() {
        return cars.stream()
                .filter(car -> !car.isRented())
                .toList();
    }

    public Optional<Car> getCarByPlate(String plateNumber) {
        return cars.stream()
                .filter(car -> car.getPlateNumber().equals(plateNumber))
                .findFirst();
    }

    public synchronized boolean rentCar(String plateNumber, Dates dates) {
        Optional<Car> car = getCarByPlate(plateNumber);
        if (car.isPresent() && !car.get().isRented()) {
            car.get().setRented(true);
            car.get().setDates(dates);
            return true;
        }
        return false;
    }

    public synchronized boolean returnCar(String plateNumber) {
        Optional<Car> car = getCarByPlate(plateNumber);
        if (car.isPresent() && car.get().isRented()) {
            car.get().setRented(false);
            car.get().setDates(null);
            return true;
        }
        return false;
    }
}
