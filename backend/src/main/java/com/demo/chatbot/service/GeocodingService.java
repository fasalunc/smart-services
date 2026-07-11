package com.demo.chatbot.service;

import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.Map;

/**
 * Resolves a human-readable location name from coordinates or a city string.
 * Uses Google Maps Geocoding when maps.api.key is configured; otherwise falls
 * back to a small mock lookup so the app runs with zero external configuration.
 */
@Service
public class GeocodingService {

    private static final Logger logger = LoggerFactory.getLogger(GeocodingService.class);

    private static final Map<String, String> CITY_LOOKUP = Map.of(
            "bangalore", "Bangalore, Karnataka, India",
            "hyderabad", "Hyderabad, Telangana, India",
            "new york", "New York, NY, USA",
            "delhi", "Delhi, India"
    );

    private static final List<Map<String, Object>> COORD_LOOKUP = List.of(
            Map.of("lat", 12.9716, "lng", 77.5946, "name", "Bangalore, Karnataka, India"),
            Map.of("lat", 17.3850, "lng", 78.4867, "name", "Hyderabad, Telangana, India"),
            Map.of("lat", 28.6139, "lng", 77.2090, "name", "Delhi, India"),
            Map.of("lat", 40.7128, "lng", -74.0060, "name", "New York, NY, USA")
    );

    @Value("${maps.api.key:}")
    private String mapsApiKey;

    private boolean mockMaps;

    @PostConstruct
    public void init() {
        this.mockMaps = mapsApiKey == null || mapsApiKey.isBlank() || "YOUR_GOOGLE_MAPS_API_KEY".equals(mapsApiKey);
        if (this.mockMaps) {
            logger.info("Geocoding running in MOCK mode (no Google Maps key configured).");
        }
    }

    public String resolveName(Double lat, Double lng, String city) {
        if (mockMaps) {
            return mockResolve(lat, lng, city);
        }
        try {
            String url;
            if (lat != null && lng != null) {
                url = "https://maps.googleapis.com/maps/api/geocode/json?latlng=" + lat + "," + lng;
            } else if (city != null && !city.isBlank()) {
                url = "https://maps.googleapis.com/maps/api/geocode/json?address=" + java.net.URLEncoder.encode(city, java.nio.charset.StandardCharsets.UTF_8);
            } else {
                return "";
            }
            url += "&key=" + mapsApiKey;
            RestTemplate rt = new RestTemplate();
            Map<String, Object> resp = rt.getForObject(url, Map.class);
            if (resp != null && "OK".equals(resp.get("status"))) {
                List<Map<String, Object>> results = (List<Map<String, Object>>) resp.get("results");
                if (results != null && !results.isEmpty()) {
                    return (String) results.get(0).get("formatted_address");
                }
            }
            logger.warn("Geocoding API returned no results; falling back to mock.");
            return mockResolve(lat, lng, city);
        } catch (Exception e) {
            logger.warn("Geocoding call failed ({}); falling back to mock.", e.getMessage());
            return mockResolve(lat, lng, city);
        }
    }

    /**
     * Resolve a city string to representative coordinates so that
     * city-based search can reuse the same nearest-professional logic as
     * GPS-based search. Returns null if it cannot be resolved.
     */
    public double[] resolveCoordinates(String city) {
        if (city == null || city.isBlank()) return null;
        if (!mockMaps) {
            try {
                String url = "https://maps.googleapis.com/maps/api/geocode/json?address="
                        + java.net.URLEncoder.encode(city, java.nio.charset.StandardCharsets.UTF_8)
                        + "&key=" + mapsApiKey;
                RestTemplate rt = new RestTemplate();
                Map<String, Object> resp = rt.getForObject(url, Map.class);
                if (resp != null && "OK".equals(resp.get("status"))) {
                    List<Map<String, Object>> results = (List<Map<String, Object>>) resp.get("results");
                    if (results != null && !results.isEmpty()) {
                        Map<String, Object> geometry = (Map<String, Object>) results.get(0).get("geometry");
                        Map<String, Object> loc = (Map<String, Object>) geometry.get("location");
                        return new double[]{((Number) loc.get("lat")).doubleValue(), ((Number) loc.get("lng")).doubleValue()};
                    }
                }
                logger.warn("Geocoding API returned no coordinates for '{}'; falling back to mock.", city);
            } catch (Exception e) {
                logger.warn("Geocoding coordinate lookup failed ({}); falling back to mock.", e.getMessage());
            }
        }
        // mock / fallback: match against known cities
        String key = city.trim().toLowerCase();
        for (Map<String, Object> loc : COORD_LOOKUP) {
            String name = ((String) loc.get("name")).toLowerCase();
            if (name.startsWith(key) || key.contains(name.split(",")[0])) {
                return new double[]{(double) loc.get("lat"), (double) loc.get("lng")};
            }
        }
        return null;
    }

    private String mockResolve(Double lat, Double lng, String city) {
        if (city != null && !city.isBlank()) {
            String key = city.trim().toLowerCase();
            if (CITY_LOOKUP.containsKey(key)) return CITY_LOOKUP.get(key);
            return "Mocked City: " + city;
        }
        if (lat != null && lng != null) {
            for (Map<String, Object> loc : COORD_LOOKUP) {
                double dlat = Math.abs((double) loc.get("lat") - lat);
                double dlng = Math.abs((double) loc.get("lng") - lng);
                if (dlat < 0.1 && dlng < 0.1) return (String) loc.get("name");
            }
            return "Mocked Location (" + lat + ", " + lng + ")";
        }
        return "Mocked Location";
    }
}
