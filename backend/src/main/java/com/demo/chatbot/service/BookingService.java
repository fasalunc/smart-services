package com.demo.chatbot.service;

import com.demo.chatbot.model.Booking;
import com.demo.chatbot.model.BookingStatus;
import com.demo.chatbot.repository.BookingRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class BookingService {
    private final BookingRepository bookingRepository;

    public BookingService(BookingRepository bookingRepository) {
        this.bookingRepository = bookingRepository;
    }

    public Booking create(Booking b) {
        b.setStatus(BookingStatus.REQUESTED);
        return bookingRepository.save(b);
    }

    public List<Booking> all() {
        return bookingRepository.findAll();
    }

    public Booking forId(Long id) {
        return bookingRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Booking not found"));
    }

    public List<Booking> forCustomer(Long customerId) {
        return bookingRepository.findByCustomerId(customerId);
    }

    public List<Booking> forProfessional(Long professionalId) {
        return bookingRepository.findByProfessionalId(professionalId);
    }

    public Booking updateStatus(Long bookingId, BookingStatus status) {
        Booking b = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new IllegalArgumentException("Booking not found"));
        b.setStatus(status);
        return bookingRepository.save(b);
    }
}
