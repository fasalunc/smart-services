package com.demo.chatbot.model;

import jakarta.persistence.*;

@Entity
@Table(name = "professional")
public class Professional {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String name;
    private String serviceType;
    private String location;
    private double lat;
    private double lng;
    private boolean available;

    @Column(name = "phone")
    private String phone;

    @Column(name = "rating_average", columnDefinition = "double default 0.0")
    private double ratingAverage;

    @Column(name = "rating_count", columnDefinition = "int default 0")
    private int ratingCount;

    @Column(name = "app_user_id")
    private Long appUserId;

    public Professional() {}

    public Professional(String name, String serviceType, String location, double lat, double lng, boolean available, String phone) {
        this.name = name;
        this.serviceType = serviceType;
        this.location = location;
        this.lat = lat;
        this.lng = lng;
        this.available = available;
        this.phone = phone;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getServiceType() { return serviceType; }
    public void setServiceType(String serviceType) { this.serviceType = serviceType; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public double getLat() { return lat; }
    public void setLat(double lat) { this.lat = lat; }
    public double getLng() { return lng; }
    public void setLng(double lng) { this.lng = lng; }
    public boolean isAvailable() { return available; }
    public void setAvailable(boolean available) { this.available = available; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public double getRatingAverage() { return ratingAverage; }
    public void setRatingAverage(double ratingAverage) { this.ratingAverage = ratingAverage; }
    public int getRatingCount() { return ratingCount; }
    public void setRatingCount(int ratingCount) { this.ratingCount = ratingCount; }
    public Long getAppUserId() { return appUserId; }
    public void setAppUserId(Long appUserId) { this.appUserId = appUserId; }
}
