package com.demo.chatbot.controller;

import com.demo.chatbot.service.GeocodingService;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class GeocodingServiceTest {

    @Test
    void mockMode_resolvesKnownCity() {
        GeocodingService svc = new GeocodingService();
        // maps.api.key is blank by default -> mock mode
        String name = svc.resolveName(null, null, "Bangalore");
        assertEquals("Bangalore, Karnataka, India", name);
    }

    @Test
    void mockMode_resolvesKnownCoords() {
        GeocodingService svc = new GeocodingService();
        String name = svc.resolveName(12.9716, 77.5946, null);
        assertEquals("Bangalore, Karnataka, India", name);
    }

    @Test
    void mockMode_unknownCityPrefixesMocked() {
        GeocodingService svc = new GeocodingService();
        String name = svc.resolveName(null, null, "Atlantis");
        assertTrue(name.startsWith("Mocked City"));
    }
}
