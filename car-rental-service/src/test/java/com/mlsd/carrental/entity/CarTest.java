package com.mlsd.carrental.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.mlsd.carrental.web.Dates;

class CarTest {

    @Test
    void newCarStartsUnrentedWithExpectedFields() {
        Car car = new Car("11AA22", "Ferrari", "Roma", 150);

        assertEquals("11AA22", car.getPlateNumber());
        assertEquals("Ferrari", car.getBrand());
        assertEquals("Roma", car.getModel());
        assertEquals(150, car.getPrice());
        assertFalse(car.isRented());
        assertNull(car.getDates());
    }

    @Test
    void datesValidationSupportsExpectedFormatsAndRejectsInvalidRanges() {
        assertTrue(new Dates("11/11/2017", "1/1/2018").isValid());
        assertTrue(new Dates("2026-12-01", "2026-12-05").isValid());
        assertTrue(new Dates("05/12/2026", "05/12/2026").isValid());

        assertFalse(new Dates("05/12/2026", "01/12/2026").isValid());
        assertFalse(new Dates("", "05/12/2026").isValid());
        assertFalse(new Dates("invalid-date", "05/12/2026").isValid());
    }
}
