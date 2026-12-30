package com.mlsd.billing.entity;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "bookings")
public class Booking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "plate_number", nullable = false, length = 32)
    private String plateNumber;

    @Column(nullable = false, length = 64)
    private String brand;

    @Column(length = 64)
    private String model;

    @Column(name = "begin_date", length = 32)
    private String beginDate;

    @Column(name = "end_date", length = 32)
    private String endDate;

    @Column(nullable = false)
    private int days;

    @Column(name = "daily_price", nullable = false)
    private int dailyPrice;

    @Column(name = "discount_percent", nullable = false)
    private int discountPercent;

    @Column(name = "total_price", nullable = false)
    private int totalPrice;

    @Column(nullable = false, length = 16)
    private String status;

    @Column(name = "receipt_file", length = 128)
    private String receiptFile;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    public Booking() {
    }

    public Booking(String plateNumber, String brand, String model,
                   String beginDate, String endDate,
                   int days, int dailyPrice, int discountPercent, int totalPrice,
                   String status, String receiptFile) {
        this.plateNumber = plateNumber;
        this.brand = brand;
        this.model = model != null ? model : "";
        this.beginDate = beginDate;
        this.endDate = endDate;
        this.days = days;
        this.dailyPrice = dailyPrice;
        this.discountPercent = discountPercent;
        this.totalPrice = totalPrice;
        this.status = status;
        this.receiptFile = receiptFile;
        this.createdAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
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

    public String getBeginDate() {
        return beginDate;
    }

    public void setBeginDate(String beginDate) {
        this.beginDate = beginDate;
    }

    public String getEndDate() {
        return endDate;
    }

    public void setEndDate(String endDate) {
        this.endDate = endDate;
    }

    public int getDays() {
        return days;
    }

    public void setDays(int days) {
        this.days = days;
    }

    public int getDailyPrice() {
        return dailyPrice;
    }

    public void setDailyPrice(int dailyPrice) {
        this.dailyPrice = dailyPrice;
    }

    public int getDiscountPercent() {
        return discountPercent;
    }

    public void setDiscountPercent(int discountPercent) {
        this.discountPercent = discountPercent;
    }

    public int getTotalPrice() {
        return totalPrice;
    }

    public void setTotalPrice(int totalPrice) {
        this.totalPrice = totalPrice;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getReceiptFile() {
        return receiptFile;
    }

    public void setReceiptFile(String receiptFile) {
        this.receiptFile = receiptFile;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
