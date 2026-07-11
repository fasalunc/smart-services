package com.demo.chatbot.controller;

import com.demo.chatbot.model.Professional;
import com.demo.chatbot.service.GeocodingService;
import com.demo.chatbot.service.ProfessionalService;
import com.demo.chatbot.service.ServiceTypeService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;

import java.util.*;

@RestController
@RequestMapping("/api")
public class ChatbotController {

    private static final Logger logger = LoggerFactory.getLogger(ChatbotController.class);

    private final ServiceTypeService serviceTypeService;
    private final ProfessionalService professionalService;
    private final GeocodingService geocodingService;

    @Value("${openai.api.key:YOUR_OPENAI_API_KEY}")
    private String openaiApiKey;

    @Value("${openai.model:gpt-4o-mini}")
    private String openaiModel;

    @Value("${mock.openai:true}")
    private boolean mockOpenAI;

    public ChatbotController(ServiceTypeService serviceTypeService,
                             ProfessionalService professionalService,
                             GeocodingService geocodingService) {
        this.serviceTypeService = serviceTypeService;
        this.professionalService = professionalService;
        this.geocodingService = geocodingService;
    }

    @PostMapping("/extractServiceType")
    public Map<String, Object> extractServiceType(
            @RequestBody Map<String, String> body,
            @RequestParam(name = "page", required = false, defaultValue = "0") int page,
            @RequestParam(name = "size", required = false, defaultValue = "5") int size
    ) {
        String query = body.get("query");
        List<String> serviceTypes = serviceTypeService.getAllServiceTypes();
        String prompt = "Given the following user query, extract the exact service type from this list: "
                + String.join(", ", serviceTypes)
                + ".\nUser query: \"" + query + "\"\nRespond with only the service type or empty if not found.";

        String serviceType = callOpenAI(prompt, serviceTypes, query);
        serviceType = serviceType != null ? serviceType.trim().toLowerCase() : "";

        if (!serviceTypes.contains(serviceType)) {
            serviceType = "";
        }
        Map<String, Object> resp = new HashMap<>();
        resp.put("serviceType", serviceType);
        if (serviceType.isEmpty()) {
            resp.put("message", "Sorry, the requested service is not available. Please select from the available services below.");
            int fromIndex = Math.max(0, page * size);
            int toIndex = Math.min(serviceTypes.size(), fromIndex + size);
            List<String> pagedServices = fromIndex < toIndex ? serviceTypes.subList(fromIndex, toIndex) : Collections.emptyList();
            resp.put("availableServices", pagedServices);
            resp.put("totalServices", serviceTypes.size());
            resp.put("page", page);
            resp.put("size", size);
        }
        return resp;
    }

    @GetMapping("/findProfessionals")
    public List<Map<String, Object>> findProfessionals(
            @RequestParam String serviceType,
            @RequestParam(required = false) Double lat,
            @RequestParam(required = false) Double lng,
            @RequestParam(required = false) String city
    ) {
        List<Professional> found;
        String locationName = "";
        if (lat != null && lng != null) {
            found = professionalService.findNearest(serviceType, lat, lng);
            locationName = geocodingService.resolveName(lat, lng, null);
        } else if (city != null && !city.isBlank()) {
            locationName = geocodingService.resolveName(null, null, city);
            double[] coords = geocodingService.resolveCoordinates(city);
            if (coords != null) {
                found = professionalService.findNearest(serviceType, coords[0], coords[1]);
            } else {
                // fall back to exact location-string match if the city can't be geocoded
                found = professionalService.findByServiceTypeAndLocation(serviceType, city);
            }
        } else {
            found = Collections.emptyList();
        }

        List<Map<String, Object>> result = new ArrayList<>();
        for (Professional pro : found) {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("id", pro.getId());
            map.put("name", pro.getName());
            map.put("serviceType", pro.getServiceType());
            map.put("phone", pro.getPhone() != null ? pro.getPhone() : "N/A");
            map.put("address", pro.getLocation());
            map.put("ratingAverage", pro.getRatingAverage());
            map.put("ratingCount", pro.getRatingCount());
            map.put("available", pro.isAvailable());
            result.add(map);
        }
        if (!locationName.isBlank()) {
            Map<String, Object> meta = new LinkedHashMap<>();
            meta.put("locationName", locationName);
            result.add(0, meta);
        }
        return result;
    }

    @PostMapping("/reloadServiceTypeCache")
    public ResponseEntity<String> reloadServiceTypeCache() {
        serviceTypeService.reloadCache();
        return ResponseEntity.ok("Service type cache reloaded");
    }

    private String callOpenAI(String prompt, List<String> serviceTypes, String query) {
        if (mockOpenAI || "YOUR_OPENAI_API_KEY".equals(openaiApiKey)) {
            logger.info("Using MOCK OpenAI service-type extraction (mock.openai={}, keyConfigured={}).",
                    mockOpenAI, !"YOUR_OPENAI_API_KEY".equals(openaiApiKey));
            String queryLower = query.toLowerCase();
            for (String type : serviceTypes) {
                if (queryLower.contains(type.toLowerCase())) return type;
            }
            return "";
        }
        try {
            RestTemplate restTemplate = new RestTemplate();
            String url = "https://api.openai.com/v1/chat/completions";
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBearerAuth(openaiApiKey);

            Map<String, Object> message = new LinkedHashMap<>();
            message.put("role", "user");
            message.put("content", prompt);

            Map<String, Object> reqBody = new LinkedHashMap<>();
            reqBody.put("model", openaiModel);
            reqBody.put("messages", List.of(message));
            reqBody.put("max_tokens", 20);
            reqBody.put("temperature", 0);

            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(reqBody, headers);
            ResponseEntity<Map> response = restTemplate.postForEntity(url, entity, Map.class);

            if (response.getStatusCode() == HttpStatus.OK && response.getBody() != null) {
                List<Map<String, Object>> choices = (List<Map<String, Object>>) response.getBody().get("choices");
                if (choices != null && !choices.isEmpty()) {
                    Map<String, Object> msg = (Map<String, Object>) choices.get(0).get("message");
                    return (String) msg.get("content");
                }
            }
            logger.warn("OpenAI returned non-OK status: {}", response.getStatusCode());
        } catch (Exception e) {
            logger.warn("OpenAI call failed ({}); falling back to mock extraction.", e.getMessage());
            String queryLower = query.toLowerCase();
            for (String type : serviceTypes) {
                if (queryLower.contains(type.toLowerCase())) return type;
            }
        }
        return "";
    }
}
