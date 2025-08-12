package com.demo.chatbot.controller;

import com.demo.chatbot.service.ServiceTypeService;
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

    @Value("${openai.api.key}")
    private String openaiApiKey;

    @Autowired
    private Environment env;

    @PostMapping("/extractServiceType")
    public Map<String, String> extractServiceType(@RequestBody Map<String, String> body) {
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
        Map<String, String> resp = new HashMap<>();
        resp.put("serviceType", serviceType);
        return resp;
    }

    @GetMapping("/findProfessionals")
    public List<Map<String, String>> findProfessionals(
            @RequestParam String serviceType,
            @RequestParam(required = false) Double lat,
            @RequestParam(required = false) Double lng,
            @RequestParam(required = false) String city
    ) {
        // Mock data, replace with your DB/service lookup
        List<Map<String, String>> professionals = new ArrayList<>();
        List<String> serviceTypes = serviceTypeService.getAllServiceTypes();
        if (serviceTypes.contains(serviceType)) {
            for (int i = 1; i <= 3; i++) {
                Map<String, String> pro = new HashMap<>();
                pro.put("name", serviceType.substring(0, 1).toUpperCase() + serviceType.substring(1) + " Pro " + i);
                pro.put("serviceType", serviceType);
                pro.put("phone", "99999" + i + "000" + i);
                pro.put("address", city != null ? city : "Local Area");
                professionals.add(pro);
            }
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