package com.smartparking.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartparking.dto.request.LoginRequest;
import com.smartparking.dto.request.VehicleEntryRequest;
import com.smartparking.config.TestCacheConfig;
import com.smartparking.entity.SlotType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * End-to-end style test through the real Spring context (H2 in-memory DB,
 * seeded admin/user accounts) exercising auth -> entry -> available flow.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles({"dev", "test"})
@Import(TestCacheConfig.class)
class ParkingIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void unauthenticatedEntry_isRejected() throws Exception {
        VehicleEntryRequest request = new VehicleEntryRequest();
        request.setLicensePlate("NOAUTH1");
        request.setSlotType(SlotType.COMPACT);

        mockMvc.perform(post("/api/parking/entry")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void availableSlots_isPubliclyReadable() throws Exception {
        mockMvc.perform(get("/api/parking/available"))
                .andExpect(status().isOk());
    }

    @Test
    void loginThenEntry_succeeds() throws Exception {
        LoginRequest login = new LoginRequest();
        login.setUsername("user");
        login.setPassword("user123");

        String loginResponse = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(login)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        String token = objectMapper.readTree(loginResponse).get("token").asText();

        VehicleEntryRequest entryRequest = new VehicleEntryRequest();
        entryRequest.setLicensePlate("INTEG-1");
        entryRequest.setSlotType(SlotType.COMPACT);

        mockMvc.perform(post("/api/parking/entry")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(entryRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.licensePlate").value("INTEG-1"))
                .andExpect(jsonPath("$.active").value(true));
    }

    @Test
    void userRole_cannotSearch_forbidden() throws Exception {
        LoginRequest login = new LoginRequest();
        login.setUsername("user");
        login.setPassword("user123");

        String loginResponse = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(login)))
                .andReturn().getResponse().getContentAsString();

        String token = objectMapper.readTree(loginResponse).get("token").asText();

        mockMvc.perform(get("/api/parking/search?query=ABC")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }
}
