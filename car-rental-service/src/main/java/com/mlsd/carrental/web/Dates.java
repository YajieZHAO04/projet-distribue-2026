package com.mlsd.carrental.web;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnore;

import jakarta.persistence.Embeddable;

@Embeddable
public class Dates {

    private static final List<DateTimeFormatter> SUPPORTED_FORMATS = List.of(
            DateTimeFormatter.ofPattern("d/M/yyyy"),
            DateTimeFormatter.ISO_LOCAL_DATE
    );

    @JsonAlias("startDate")
    private String begin;

    @JsonAlias("endDate")
    private String end;

    public Dates() {
    }

    public Dates(String begin, String end) {
        this.begin = begin;
        this.end = end;
    }

    public String getBegin() {
        return begin;
    }

    public void setBegin(String begin) {
        this.begin = begin;
    }

    public String getEnd() {
        return end;
    }

    public void setEnd(String end) {
        this.end = end;
    }

    @JsonIgnore
    public boolean isValid() {
        if (begin == null || begin.isBlank() || end == null || end.isBlank()) {
            return false;
        }
        LocalDate startDate = parseDate(begin.trim());
        LocalDate endDate = parseDate(end.trim());
        if (startDate == null || endDate == null) {
            return false;
        }
        return !endDate.isBefore(startDate);
    }

    @JsonIgnore
    public int daysInclusive() {
        if (!isValid()) {
            return 1;
        }
        LocalDate startDate = parseDate(begin.trim());
        LocalDate endDate = parseDate(end.trim());
        return (int) ChronoUnit.DAYS.between(startDate, endDate) + 1;
    }

    private static LocalDate parseDate(String value) {
        for (DateTimeFormatter formatter : SUPPORTED_FORMATS) {
            try {
                return LocalDate.parse(value, formatter);
            } catch (DateTimeParseException ignored) {
            }
        }
        return null;
    }
}
