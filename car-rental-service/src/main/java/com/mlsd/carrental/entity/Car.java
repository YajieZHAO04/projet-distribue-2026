package com.mlsd.carrental.entity;

import java.util.Objects;

import com.mlsd.carrental.web.Dates;

import jakarta.persistence.AttributeOverride;
import jakarta.persistence.AttributeOverrides;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "cars")
public class Car {

    @Id
    @Column(name = "plate_number", nullable = false, length = 32)
    private String plateNumber;

    @Column(nullable = false, length = 64)
    private String brand;

    @Column(length = 64)
    private String model;

    @Column(nullable = false)
    private int price;

    @Column(nullable = false)
    private boolean rented;

    @Embedded
    @AttributeOverrides({
            @AttributeOverride(name = "begin", column = @Column(name = "rent_begin", length = 32)),
            @AttributeOverride(name = "end", column = @Column(name = "rent_end", length = 32))
    })
    private Dates dates;

    public Car() {
    }

    public Car(String plateNumber, String brand, int price) {
        this(plateNumber, brand, "", price);
    }

    public Car(String plateNumber, String brand, String model, int price) {
        this.plateNumber = plateNumber;
        this.brand = brand;
        this.model = model != null ? model : "";
        this.price = price;
        this.rented = false;
        this.dates = null;
    }

    public String getPlateNumber() {
        return plateNumber;
    }

    public void setPlateNumber(String plateNumber) {
        this.plateNumber = plateNumber;
    }

    public String getBrand() {
        return brand;
    }

    public void setBrand(String brand) {
        this.brand = brand;
    }

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model != null ? model : "";
    }

    public int getPrice() {
        return price;
    }

    public void setPrice(int price) {
        this.price = price;
    }

    public boolean isRented() {
        return rented;
    }

    public void setRented(boolean rented) {
        this.rented = rented;
    }

    public Dates getDates() {
        return dates;
    }

    public void setDates(Dates dates) {
        this.dates = dates;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Car other)) {
            return false;
        }
        return Objects.equals(plateNumber, other.plateNumber);
    }

    @Override
    public int hashCode() {
        return Objects.hash(plateNumber);
    }

    @Override
    public String toString() {
        return "Car{plateNumber='" + plateNumber + "', brand='" + brand
                + "', model='" + model + "', price=" + price
                + ", rented=" + rented + "}";
    }
}
