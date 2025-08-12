package com.demo.chatbot.controller;

import com.demo.chatbot.service.ServiceTypeService;
import com.demo.chatbot.service.ProfessionalService;
import com.demo.chatbot.model.Professional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.env.Environment;

import java.util.*;

@RestController
@RequestMapping("/api")
public class ChatbotController {

    @Autowired
    private ServiceTypeService serviceTypeService;

    @Autowired
    private ProfessionalService professionalService;

    @Value("${openai.api.key}")
    private String openaiApiKey;

    @Autowired
    private Environment env;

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

        // Only return if it's in the allowed list
        if (!serviceTypes.contains(serviceType)) {
            serviceType = "";
        }
        Map<String, Object> resp = new HashMap<>();
        resp.put("serviceType", serviceType);
        if (serviceType.isEmpty()) {
            resp.put("message", "Sorry, the requested service is not available. Please select from the available services below.");
            // Pagination logic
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
    public List<Map<String, String>> findProfessionals(
            @RequestParam String serviceType,
            @RequestParam(required = false) Double lat,
            @RequestParam(required = false) Double lng,
            @RequestParam(required = false) String city
    ) {
        List<Map<String, String>> professionals = new ArrayList<>();
        List<Professional> found = new ArrayList<>();

        if (lat != null && lng != null) {
            found = professionalService.findNearest(serviceType, lat, lng);
        } else if (city != null && !city.isBlank()) {
            found = professionalService.findByServiceTypeAndLocation(serviceType, city);
        }

        for (Professional pro : found) {
            Map<String, String> map = new HashMap<>();
            map.put("name", pro.getName());
            map.put("serviceType", pro.getServiceType());
            map.put("phone", "N/A"); // Add phone if available in your model
            map.put("address", pro.getLocation());
            professionals.add(map);
        }
        return professionals;
    }

    @PostMapping("/reloadServiceTypeCache")
    public ResponseEntity<String> reloadServiceTypeCache() {
        serviceTypeService.reloadCache();
        return ResponseEntity.ok("Service type cache reloaded");
    }

    private String callOpenAI(String prompt, List<String> serviceTypes, String query) {
        // Mock OpenAI if enabled
        boolean mockOpenAI = Boolean.parseBoolean(env.getProperty("mock.openai", "false"));
        if (mockOpenAI) {
            // Simple mock: match service type in user query
            String queryLower = query.toLowerCase();
            for (String type : serviceTypes) {
                if (queryLower.contains(type.toLowerCase())) {
                    return type;
                }
            }
            return "";
        }
        try {
            RestTemplate restTemplate = new RestTemplate();
            String url = "https://api.openai.com/v1/completions";
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBearerAuth(openaiApiKey);

            Map<String, Object> reqBody = new HashMap<>();
            reqBody.put("model", "text-davinci-003");
            reqBody.put("prompt", prompt);
            reqBody.put("max_tokens", 10);
            reqBody.put("temperature", 0);

            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(reqBody, headers);
            ResponseEntity<Map> response = restTemplate.postForEntity(url, entity, Map.class);

            if (response.getStatusCode() == HttpStatus.OK && response.getBody() != null) {
                List<Map<String, Object>> choices = (List<Map<String, Object>>) response.getBody().get("choices");
                if (choices != null && !choices.isEmpty()) {
                    return (String) choices.get(0).get("text");
                }
            }
        } catch (Exception e) {
            // Log error
        }
        return "";
    }
}