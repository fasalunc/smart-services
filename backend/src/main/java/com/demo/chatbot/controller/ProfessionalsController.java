package com.demo.chatbot.controller;

import com.demo.chatbot.model.Professional;
import com.demo.chatbot.security.JwtPrincipal;
import com.demo.chatbot.service.ProfessionalService;
import com.demo.chatbot.service.RatingService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/professionals")
public class ProfessionalsController {

    private final ProfessionalService professionalService;
    private final RatingService ratingService;

    public ProfessionalsController(ProfessionalService professionalService, RatingService ratingService) {
        this.professionalService = professionalService;
        this.ratingService = ratingService;
    }

    @GetMapping
    public List<Professional> list() {
        return professionalService.findAll();
    }

    @GetMapping("/{id}/rating")
    public Map<String, Object> rating(@PathVariable Long id) {
        return Map.of(
                "professionalId", id,
                "average", ratingService.average(id),
                "count", ratingService.count(id));
    }
}
