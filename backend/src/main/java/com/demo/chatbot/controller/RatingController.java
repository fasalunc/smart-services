package com.demo.chatbot.controller;

import com.demo.chatbot.model.Rating;
import com.demo.chatbot.security.JwtPrincipal;
import com.demo.chatbot.service.BookingService;
import com.demo.chatbot.service.RatingService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/ratings")
public class RatingController {

    private final RatingService ratingService;
    private final BookingService bookingService;

    public RatingController(RatingService ratingService, BookingService bookingService) {
        this.ratingService = ratingService;
        this.bookingService = bookingService;
    }

    public record RatingRequest(@NotNull Long professionalId,
                                Long bookingId,
                                @Min(1) @Max(5) int stars,
                                String comment) {}

    @PostMapping
    public ResponseEntity<?> submit(@AuthenticationPrincipal JwtPrincipal principal,
                                    @Valid @RequestBody RatingRequest req) {
        if (!"CUSTOMER".equals(principal.getRole())) {
            return ResponseEntity.status(403).body(Map.of("error", "Only customers can rate"));
        }
        // optional: require a completed booking for this pro
        if (req.bookingId() != null) {
            bookingService.forCustomer(principal.getUserId()).stream()
                    .filter(b -> b.getId().equals(req.bookingId()) && b.getProfessionalId().equals(req.professionalId()))
                    .findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("Booking not found for this customer/professional"));
        }
        Rating r = new Rating(req.bookingId(), req.professionalId(), principal.getUserId(), req.stars(), req.comment());
        return ResponseEntity.ok(ratingService.submit(r));
    }

    @GetMapping("/professional/{proId}")
    public List<Rating> forProfessional(@PathVariable Long proId) {
        return ratingService.forProfessional(proId);
    }

    @GetMapping("/professional/{proId}/summary")
    public Map<String, Object> summary(@PathVariable Long proId) {
        return Map.of("average", ratingService.average(proId), "count", ratingService.count(proId));
    }
}
