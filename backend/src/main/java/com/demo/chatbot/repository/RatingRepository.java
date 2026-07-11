package com.demo.chatbot.repository;

import com.demo.chatbot.model.Rating;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface RatingRepository extends JpaRepository<Rating, Long> {
    List<Rating> findByProfessionalId(Long professionalId);

    Optional<Rating> findByBookingId(Long bookingId);

    @Query("SELECT COALESCE(AVG(r.stars), 0) FROM Rating r WHERE r.professionalId = :proId")
    Double averageStars(@Param("proId") Long professionalId);

    @Query("SELECT COUNT(r) FROM Rating r WHERE r.professionalId = :proId")
    Long countByProfessional(@Param("proId") Long professionalId);
}
