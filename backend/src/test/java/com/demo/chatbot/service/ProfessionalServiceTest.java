package com.demo.chatbot.service;

import com.demo.chatbot.model.Professional;
import com.demo.chatbot.repository.ProfessionalRepository;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ProfessionalServiceTest {

    @Test
    void findNearest_ordersByDistance() {
        ProfessionalRepository repo = mock(ProfessionalRepository.class);
        Professional near = new Professional("Near", "plumber", "A", 12.97, 77.64, true, "111");
        Professional far = new Professional("Far", "plumber", "B", 13.10, 77.60, true, "222");
        when(repo.findByServiceTypeIgnoreCaseAndAvailableTrue("plumber")).thenReturn(List.of(far, near));

        ProfessionalService svc = new ProfessionalService(repo);
        List<Professional> result = svc.findNearest("plumber", 12.9719, 77.6412);

        assertEquals(2, result.size());
        assertEquals("Near", result.get(0).getName());
        assertEquals("Far", result.get(1).getName());
    }

    @Test
    void findByServiceTypeAndLocation_matchesCityCaseInsensitive() {
        ProfessionalRepository repo = mock(ProfessionalRepository.class);
        Professional p = new Professional("Ramesh", "plumber", "Indiranagar", 12.97, 77.64, true, "111");
        when(repo.findAll()).thenReturn(List.of(p));

        ProfessionalService svc = new ProfessionalService(repo);
        List<Professional> result = svc.findByServiceTypeAndLocation("PLUMBER", "indiranagar");

        assertEquals(1, result.size());
        assertEquals("Ramesh", result.get(0).getName());
    }
}
