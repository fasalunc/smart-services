package com.demo.chatbot.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "booking")
public class Booking {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "customer_id", nullable = false)
    private Long customerId;

    @Column(name = "professional_id", nullable = false)
    private Long professionalId;

    @Column(name = "service_type")
    private String serviceType;

    private double lat;
    private double lng;

    @Column(name = "location_name")
    private String locationName;

    @Enumerated(EnumType.STRING)
    private BookingStatus status = BookingStatus.REQUESTED;

    @Column(name = "note", length = 1000)
    private String note;

    @Column(name = "created_at")
    private Instant createdAt = Instant.now();

    public Booking() {}

    public Booking(Long customerId, Long professionalId, String serviceType, double lat, double lng, String locationName, String note) {
        this.customerId = customerId;
        this.professionalId = professionalId;
        this.serviceType = serviceType;
        this.lat = lat;
        this.lng = lng;
        this.locationName = locationName;
        this.note = note;
    }

    public Long getId() { return id; }
    public Long getCustomerId() { return customerId; }
    public void setCustomerId(Long customerId) { this.customerId = customerId; }
    public Long getProfessionalId() { return professionalId; }
    public void setProfessionalId(Long professionalId) { this.professionalId = professionalId; }
    public String getServiceType() { return serviceType; }
    public void setServiceType(String serviceType) { this.serviceType = serviceType; }
    public double getLat() { return lat; }
    public void setLat(double lat) { this.lat = lat; }
    public double getLng() { return lng; }
    public void setLng(double lng) { this.lng = lng; }
    public String getLocationName() { return locationName; }
    public void setLocationName(String locationName) { this.locationName = locationName; }
    public BookingStatus getStatus() { return status; }
    public void setStatus(BookingStatus status) { this.status = status; }
    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
