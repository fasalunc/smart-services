package com.demo.chatbot.repository;

import com.demo.chatbot.model.Professional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProfessionalRepository extends JpaRepository<Professional, Long> {
    List<Professional> findByServiceTypeIgnoreCaseAndAvailableTrue(String serviceType);
}
