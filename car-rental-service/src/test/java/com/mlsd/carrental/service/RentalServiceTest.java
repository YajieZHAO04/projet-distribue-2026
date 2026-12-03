package com.mlsd.carrental.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.mlsd.carrental.web.Dates;

class RentalServiceTest {

    private RentalService rentalService;

    @BeforeEach
    void setUp() {
        rentalService = new RentalService();
    }

    @Test
    void testGetAllCars() {
        assertEquals(4, rentalService.getAllCars().size());
    }

    @Test
    void testRentAndReturnCar() {
        Dates dates = new Dates("01/12/2026", "05/12/2026");

        assertTrue(rentalService.rentCar("AA-111-BB", dates));
        assertFalse(rentalService.rentCar("AA-111-BB", dates));
        assertEquals(3, rentalService.getUnrentedCars().size());

        assertTrue(rentalService.returnCar("AA-111-BB"));
        assertFalse(rentalService.returnCar("AA-111-BB"));
        assertEquals(4, rentalService.getUnrentedCars().size());
    }
}
