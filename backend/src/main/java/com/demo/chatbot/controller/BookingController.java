package com.demo.chatbot.controller;

import com.demo.chatbot.model.Booking;
import com.demo.chatbot.model.BookingStatus;
import com.demo.chatbot.model.Professional;
import com.demo.chatbot.security.JwtPrincipal;
import com.demo.chatbot.service.BookingService;
import com.demo.chatbot.service.ProfessionalService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {

    private final BookingService bookingService;
    private final ProfessionalService professionalService;

    public BookingController(BookingService bookingService, ProfessionalService professionalService) {
        this.bookingService = bookingService;
        this.professionalService = professionalService;
    }

    public record BookingRequest(
            @NotNull Long professionalId,
            String serviceType,
            Double lat,
            Double lng,
            String locationName,
            String note) {}

    @PostMapping
    public ResponseEntity<?> create(@AuthenticationPrincipal JwtPrincipal principal,
                                    @Valid @RequestBody BookingRequest req) {
        if (!"CUSTOMER".equals(principal.getRole())) {
            return ResponseEntity.status(403).body(Map.of("error", "Only customers can create bookings"));
        }
        Booking b = new Booking(principal.getUserId(), req.professionalId(), req.serviceType(),
                req.lat() == null ? 0 : req.lat(), req.lng() == null ? 0 : req.lng(),
                req.locationName(), req.note());
        Booking saved = bookingService.create(b);
        return ResponseEntity.ok(saved);
    }

    @GetMapping("/me")
    public List<Booking> mine(@AuthenticationPrincipal JwtPrincipal principal) {
        return bookingService.forCustomer(principal.getUserId());
    }

    @GetMapping("/professional/me")
    public List<Booking> incoming(@AuthenticationPrincipal JwtPrincipal principal) {
        Optional<Professional> pro = professionalService.findByAppUserId(principal.getUserId());
        if (pro.isEmpty()) return List.of();
        return bookingService.forProfessional(pro.get().getId());
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<?> updateStatus(@AuthenticationPrincipal JwtPrincipal principal,
                                         @PathVariable Long id,
                                         @RequestBody Map<String, String> body) {
        Booking existing = bookingService.forId(id);
        // only the professional assigned (or admin) may change status
        boolean isOwner = principal.getUserId().equals(existing.getProfessionalId())
                || professionalService.findByAppUserId(principal.getUserId())
                    .map(p -> p.getId().equals(existing.getProfessionalId()))
                    .orElse(false);
        if (!"ADMIN".equals(principal.getRole()) && !isOwner) {
            return ResponseEntity.status(403).body(Map.of("error", "Not authorized"));
        }
        BookingStatus status = BookingStatus.valueOf(body.get("status"));
        Booking b = bookingService.updateStatus(id, status);
        return ResponseEntity.ok(b);
    }
}
