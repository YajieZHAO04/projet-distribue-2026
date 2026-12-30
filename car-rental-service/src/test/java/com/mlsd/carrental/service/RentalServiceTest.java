package com.mlsd.carrental.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;

import com.mlsd.carrental.client.RentalQuote;
import com.mlsd.carrental.entity.Car;
import com.mlsd.carrental.web.Dates;

@SpringBootTest
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class RentalServiceTest {

    @Autowired
    private RentalService rentalService;

    @Test
    void getAllCarsReturnsInitialFleetSortedByPlate() {
        List<Car> cars = rentalService.getAllCars();

        assertEquals(4, cars.size());
        assertEquals("AA-111-BB", cars.get(0).getPlateNumber());
        assertEquals("GG-444-HH", cars.get(3).getPlateNumber());
    }

    @Test
    void getCarsSupportsAvailabilityFilterAndKeywordSearch() {
        rentalService.rentCar("AA-111-BB", new Dates("01/12/2026", "05/12/2026"));

        assertEquals(3, rentalService.getCars(true, null).size());
        assertEquals(1, rentalService.getCars(false, null).size());
        assertEquals(1, rentalService.getCars(null, "tesla").size());
        assertEquals("EE-333-FF", rentalService.getCars(null, "tesla").get(0).getPlateNumber());
    }

    @Test
    void rentAndReturnWorkflowPersistsStateAndPreventsDoubleOperations() {
        Dates dates = new Dates("01/12/2026", "05/12/2026");

        assertTrue(rentalService.rentCar("AA-111-BB", dates));
        assertFalse(rentalService.rentCar("AA-111-BB", dates));

        Car rented = rentalService.getCarByPlate("AA-111-BB").orElseThrow();
        assertTrue(rented.isRented());
        assertNotNull(rented.getDates());
        assertEquals("01/12/2026", rented.getDates().getBegin());

        assertTrue(rentalService.returnCar("AA-111-BB"));
        assertFalse(rentalService.returnCar("AA-111-BB"));

        Car returned = rentalService.getCarByPlate("AA-111-BB").orElseThrow();
        assertFalse(returned.isRented());
        assertNull(returned.getDates());
    }

    @Test
    void addDeleteAndQuoteWorkAsExpected() {
        Car audi = new Car("XX-999-YY", "Audi", "RS6", 180);

        assertTrue(rentalService.addCar(audi));
        assertFalse(rentalService.addCar(audi));
        assertEquals(5, rentalService.getAllCars().size());

        RentalQuote quote = rentalService.quoteCar("XX-999-YY", new Dates("01/12/2026", "07/12/2026")).orElseThrow();
        assertEquals(7, quote.days());
        assertEquals(10, quote.discountPercent());
        assertEquals(1134, quote.totalPrice());

        assertTrue(rentalService.rentCar("XX-999-YY", new Dates("01/12/2026", "03/12/2026")));
        assertFalse(rentalService.deleteCar("XX-999-YY"));

        assertTrue(rentalService.returnCar("XX-999-YY"));
        assertTrue(rentalService.deleteCar("XX-999-YY"));
        assertEquals(Optional.empty(), rentalService.getCarByPlate("XX-999-YY"));
    }
}
