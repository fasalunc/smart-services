package com.demo.chatbot.service;

import com.demo.chatbot.model.ServiceType;
import com.demo.chatbot.repository.ServiceTypeRepository;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class ServiceTypeService {

    private final ServiceTypeRepository serviceTypeRepository;

    public ServiceTypeService(ServiceTypeRepository serviceTypeRepository) {
        this.serviceTypeRepository = serviceTypeRepository;
    }

    /**
     * Returns the live service-type catalog. The table is tiny and changes
     * rarely, so we query directly instead of caching at startup — this
     * avoids any race with deferred SQL initialization (data.sql).
     */
    public List<String> getAllServiceTypes() {
        return serviceTypeRepository.findAll().stream()
                .map(ServiceType::getType)
                .collect(Collectors.toList());
    }

    public void reloadCache() {
        // no-op kept for API compatibility with the admin reload endpoint
    }
}
