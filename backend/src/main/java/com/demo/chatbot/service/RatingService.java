package com.demo.chatbot.service;

import com.demo.chatbot.model.Rating;
import com.demo.chatbot.repository.RatingRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class RatingService {
    private final RatingRepository ratingRepository;

    public RatingService(RatingRepository ratingRepository) {
        this.ratingRepository = ratingRepository;
    }

    public Rating submit(Rating r) {
        return ratingRepository.save(r);
    }

    public List<Rating> forProfessional(Long professionalId) {
        return ratingRepository.findByProfessionalId(professionalId);
    }

    public double average(Long professionalId) {
        Double avg = ratingRepository.averageStars(professionalId);
        return avg == null ? 0.0 : avg;
    }

    public long count(Long professionalId) {
        Long c = ratingRepository.countByProfessional(professionalId);
        return c == null ? 0L : c;
    }
}
