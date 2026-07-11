package com.demo.chatbot.controller;

import com.demo.chatbot.model.AppUser;
import com.demo.chatbot.model.Booking;
import com.demo.chatbot.model.Professional;
import com.demo.chatbot.service.AppUserService;
import com.demo.chatbot.service.BookingService;
import com.demo.chatbot.service.ProfessionalService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final ProfessionalService professionalService;
    private final BookingService bookingService;
    private final AppUserService appUserService;

    public AdminController(ProfessionalService professionalService,
                           BookingService bookingService,
                           AppUserService appUserService) {
        this.professionalService = professionalService;
        this.bookingService = bookingService;
        this.appUserService = appUserService;
    }

    @GetMapping("/professionals")
    public List<Professional> listProfessionals() {
        return professionalService.findAll();
    }

    @PostMapping("/professionals")
    public Professional createProfessional(@RequestBody Professional p) {
        return professionalService.save(p);
    }

    @PatchMapping("/professionals/{id}")
    public ResponseEntity<?> updateProfessional(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        Professional p = professionalService.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Professional not found"));
        if (body.containsKey("available")) p.setAvailable((Boolean) body.get("available"));
        if (body.containsKey("phone")) p.setPhone((String) body.get("phone"));
        if (body.containsKey("location")) p.setLocation((String) body.get("location"));
        if (body.containsKey("serviceType")) p.setServiceType((String) body.get("serviceType"));
        if (body.containsKey("name")) p.setName((String) body.get("name"));
        return ResponseEntity.ok(professionalService.save(p));
    }

    @DeleteMapping("/professionals/{id}")
    public ResponseEntity<?> deleteProfessional(@PathVariable Long id) {
        professionalService.delete(id);
        return ResponseEntity.ok(Map.of("deleted", id));
    }

    @GetMapping("/bookings")
    public List<Booking> allBookings() {
        return bookingService.all();
    }

    @GetMapping("/users")
    public List<AppUser> allUsers() {
        return appUserService.all();
    }
}
