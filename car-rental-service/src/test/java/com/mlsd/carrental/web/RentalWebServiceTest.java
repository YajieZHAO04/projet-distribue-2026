package com.mlsd.carrental.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class RentalWebServiceTest {

    @Autowired
    private WebApplicationContext context;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        this.mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    @Test
    void testHealthAndCarList() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));

        mockMvc.perform(get("/cars"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(4));

        mockMvc.perform(get("/cars/AA-111-BB"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.brand").value("Ferrari"));

        mockMvc.perform(get("/cars/UNKNOWN"))
                .andExpect(status().isNotFound());
    }

    @Test
    void testRentAndReturnEndpoints() throws Exception {
        mockMvc.perform(put("/cars/AA-111-BB")
                        .param("rent", "true")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"begin\":\"01/12/2026\",\"end\":\"05/12/2026\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rented").value(true))
                .andExpect(jsonPath("$.dates.begin").value("01/12/2026"));

        mockMvc.perform(get("/cars").param("available", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3));

        mockMvc.perform(put("/cars/AA-111-BB").param("rent", "true"))
                .andExpect(status().isConflict());

        mockMvc.perform(put("/cars/AA-111-BB").param("rent", "false"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rented").value(false));
    }
}
