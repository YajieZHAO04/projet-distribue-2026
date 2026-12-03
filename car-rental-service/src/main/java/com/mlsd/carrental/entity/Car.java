package com.mlsd.carrental.entity;

import com.mlsd.carrental.web.Dates;

public class Car {

    private String plateNumber;
    private String brand;
    private String model;
    private int price;
    private boolean rented;
    private Dates dates;

    public Car() {
    }

    public Car(String plateNumber, String brand, String model, int price) {
        this.plateNumber = plateNumber;
        this.brand = brand;
        this.model = model;
        this.price = price;
        this.rented = false;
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
        this.model = model;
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
}
