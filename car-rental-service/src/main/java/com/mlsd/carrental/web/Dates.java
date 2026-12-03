package com.mlsd.carrental.web;

import com.fasterxml.jackson.annotation.JsonAlias;

public class Dates {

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
}
