package com.mlsd.carrental.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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
    void getCarsAndSingleCarWorkAndReturn404WhenMissing() throws Exception {
        mockMvc.perform(get("/cars"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(4));

        mockMvc.perform(get("/cars").param("q", "porsche"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].plateNumber").value("CC-222-DD"));

        mockMvc.perform(get("/cars/AA-111-BB"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.brand").value("Ferrari"))
                .andExpect(jsonPath("$.price").value(150))
                .andExpect(jsonPath("$.rented").value(false));

        mockMvc.perform(get("/cars/UNKNOWN"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").exists());
    }

    @Test
    void rentSupportsBothBeginEndAndStartDateEndDateFormats() throws Exception {
        mockMvc.perform(put("/cars/AA-111-BB")
                        .param("rent", "true")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"begin\":\"01/12/2026\",\"end\":\"05/12/2026\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rented").value(true))
                .andExpect(jsonPath("$.dates.begin").value("01/12/2026"))
                .andExpect(jsonPath("$.dates.end").value("05/12/2026"))
                .andExpect(jsonPath("$.dates.valid").doesNotExist());

        mockMvc.perform(put("/cars/CC-222-DD")
                        .param("rent", "true")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"startDate\":\"2026-12-10\",\"endDate\":\"2026-12-12\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rented").value(true))
                .andExpect(jsonPath("$.dates.begin").value("2026-12-10"))
                .andExpect(jsonPath("$.dates.end").value("2026-12-12"));

        mockMvc.perform(get("/cars").param("available", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void rentAndReturnHandleValidationConflictsAndMissingParam() throws Exception {
        mockMvc.perform(put("/cars/AA-111-BB"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(put("/cars/AA-111-BB")
                        .param("rent", "true")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"begin\":\"10/12/2026\",\"end\":\"05/12/2026\"}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(put("/cars/AA-111-BB").param("rent", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rented").value(true));

        mockMvc.perform(put("/cars/AA-111-BB").param("rent", "true"))
                .andExpect(status().isConflict());

        mockMvc.perform(put("/cars/AA-111-BB").param("rent", "false"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rented").value(false));

        mockMvc.perform(put("/cars/AA-111-BB").param("rent", "false"))
                .andExpect(status().isConflict());
    }

    @Test
    void createAndDeleteCarValidateInputAndProtectRentedVehicles() throws Exception {
        mockMvc.perform(post("/cars")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"plateNumber\":\"\",\"brand\":\"BMW\",\"model\":\"M3\",\"price\":-10}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/cars")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"plateNumber\":\"ZZ-888-ZZ\",\"brand\":\"BMW\",\"model\":\"M3\",\"price\":140}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.plateNumber").value("ZZ-888-ZZ"));

        mockMvc.perform(post("/cars")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"plateNumber\":\"ZZ-888-ZZ\",\"brand\":\"BMW\",\"model\":\"M3\",\"price\":140}"))
                .andExpect(status().isConflict());

        mockMvc.perform(put("/cars/ZZ-888-ZZ").param("rent", "true"))
                .andExpect(status().isOk());
        mockMvc.perform(delete("/cars/ZZ-888-ZZ"))
                .andExpect(status().isConflict());

        mockMvc.perform(put("/cars/ZZ-888-ZZ").param("rent", "false"))
                .andExpect(status().isOk());
        mockMvc.perform(delete("/cars/ZZ-888-ZZ"))
                .andExpect(status().isNoContent());
    }

    @Test
    void quoteAndBookingsEndpointsWorkGracefullyInFallbackMode() throws Exception {
        mockMvc.perform(get("/cars/AA-111-BB/quote")
                        .param("begin", "01/12/2026")
                        .param("end", "05/12/2026"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.days").value(5))
                .andExpect(jsonPath("$.totalPrice").value(750))
                .andExpect(jsonPath("$.via").value("local-fallback"));

        mockMvc.perform(get("/cars/AA-111-BB/quote")
                        .param("begin", "10/12/2026")
                        .param("end", "05/12/2026"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/cars/bookings"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.billingServiceUp").value(false))
                .andExpect(jsonPath("$.bookings").isArray());
    }
}
