package com.demo.chatbot.integration;

import com.demo.chatbot.model.AppUser;
import com.demo.chatbot.model.Professional;
import com.demo.chatbot.model.Role;
import com.demo.chatbot.repository.AppUserRepository;
import com.demo.chatbot.repository.ProfessionalRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class BookingFlowIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired AppUserRepository userRepo;
    @Autowired ProfessionalRepository proRepo;
    ObjectMapper om = new ObjectMapper();

    @BeforeEach
    void seed() {
        proRepo.deleteAll();
        userRepo.deleteAll();
        proRepo.save(new Professional("Ramesh", "plumber", "Indiranagar", 12.97, 77.64, true, "+91-1"));
    }

    @Test
    void fullFlow_registerLoginBookRate() throws Exception {
        // register customer
        String reg = mvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(om.writeValueAsString(Map.of("email", "cust@x.com", "password", "pw12345", "role", "CUSTOMER"))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String token = om.readTree(reg).get("token").asText();

        Long proId = proRepo.findAll().get(0).getId();

        // booking requires auth (401 or 403 both mean "not allowed")
        mvc.perform(post("/api/bookings").contentType(MediaType.APPLICATION_JSON)
                        .content(om.writeValueAsString(Map.of("professionalId", proId, "serviceType", "plumber"))))
                .andExpect(status().is(403));

        // create booking with token
        mvc.perform(post("/api/bookings").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(om.writeValueAsString(Map.of("professionalId", proId, "serviceType", "plumber"))))
                .andExpect(status().isOk());

        // customer sees their bookings
        mvc.perform(get("/api/bookings/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        // rate the professional
        mvc.perform(post("/api/ratings").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(om.writeValueAsString(Map.of("professionalId", proId, "stars", 5, "comment", "great"))))
                .andExpect(status().isOk());

        mvc.perform(get("/api/professionals/" + proId + "/rating"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.average").value(5.0))
                .andExpect(jsonPath("$.count").value(1));
    }

    @Test
    void adminEndpoint_forbiddenForCustomer() throws Exception {
        String reg = mvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(om.writeValueAsString(Map.of("email", "c@x.com", "password", "pw12345", "role", "CUSTOMER"))))
                .andReturn().getResponse().getContentAsString();
        String token = om.readTree(reg).get("token").asText();

        mvc.perform(get("/api/admin/professionals").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }
}
