package com.demo.chatbot.service;

import com.demo.chatbot.model.Professional;
import com.demo.chatbot.repository.ProfessionalRepository;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class ProfessionalService {
    private final ProfessionalRepository repo;

    public ProfessionalService(ProfessionalRepository repo) {
        this.repo = repo;
    }

    public List<Professional> findNearest(String serviceType, double userLat, double userLng) {
        List<Professional> all = repo.findByServiceTypeIgnoreCaseAndAvailableTrue(serviceType);

        return all.stream()
                .sorted(Comparator.comparingDouble(p -> haversine(userLat, userLng, p.getLat(), p.getLng())))
                .limit(5)
                .collect(Collectors.toList());
    }

    public List<Professional> findByServiceTypeAndLocation(String serviceType, String location) {
        return repo.findAll().stream()
                .filter(p -> p.isAvailable()
                        && p.getServiceType().equalsIgnoreCase(serviceType)
                        && p.getLocation() != null
                        && p.getLocation().equalsIgnoreCase(location))
                .collect(Collectors.toList());
    }

    public List<Professional> findAll() {
        return repo.findAll();
    }

    public Optional<Professional> findById(Long id) {
        return repo.findById(id);
    }

    public Optional<Professional> findByAppUserId(Long appUserId) {
        return repo.findAll().stream()
                .filter(p -> appUserId != null && appUserId.equals(p.getAppUserId()))
                .findFirst();
    }

    public Professional save(Professional p) {
        return repo.save(p);
    }

    public void delete(Long id) {
        repo.deleteById(id);
    }

    // Haversine distance in kilometers
    private double haversine(double lat1, double lon1, double lat2, double lon2) {
        final int R = 6371; // Radius of earth in Km
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return R * c;
    }
}
