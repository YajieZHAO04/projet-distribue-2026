package com.mlsd.carrental.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.mlsd.carrental.entity.Car;

public interface CarRepository extends JpaRepository<Car, String> {

    List<Car> findAllByOrderByPlateNumberAsc();
}
