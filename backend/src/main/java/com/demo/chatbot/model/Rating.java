package com.demo.chatbot.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "rating")
public class Rating {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "booking_id")
    private Long bookingId;

    @Column(name = "professional_id", nullable = false)
    private Long professionalId;

    @Column(name = "customer_id", nullable = false)
    private Long customerId;

    @Column(nullable = false)
    private int stars; // 1..5

    @Column(length = 1000)
    private String comment;

    @Column(name = "created_at")
    private Instant createdAt = Instant.now();

    public Rating() {}

    public Rating(Long bookingId, Long professionalId, Long customerId, int stars, String comment) {
        this.bookingId = bookingId;
        this.professionalId = professionalId;
        this.customerId = customerId;
        this.stars = stars;
        this.comment = comment;
    }

    public Long getId() { return id; }
    public Long getBookingId() { return bookingId; }
    public Long getProfessionalId() { return professionalId; }
    public Long getCustomerId() { return customerId; }
    public int getStars() { return stars; }
    public void setStars(int stars) { this.stars = stars; }
    public String getComment() { return comment; }
    public void setComment(String comment) { this.comment = comment; }
    public Instant getCreatedAt() { return createdAt; }
}
