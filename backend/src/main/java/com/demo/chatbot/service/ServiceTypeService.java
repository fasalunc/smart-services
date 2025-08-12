package com.demo.chatbot.service;

import com.demo.chatbot.model.ServiceType;
import com.demo.chatbot.repository.ServiceTypeRepository;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class ServiceTypeService {
    private List<String> serviceTypeCache = new ArrayList<>();

    private final ServiceTypeRepository serviceTypeRepository;

    public ServiceTypeService(ServiceTypeRepository serviceTypeRepository) {
        this.serviceTypeRepository = serviceTypeRepository;
    }

    @PostConstruct
    public void init() {
        reloadCache();
    }

    public List<String> getAllServiceTypes() {
        return new ArrayList<>(serviceTypeCache);
    }

    public void reloadCache() {
        List<ServiceType> all = serviceTypeRepository.findAll();
        serviceTypeCache = all.stream()
                .map(ServiceType::getType)
                .collect(Collectors.toList());
    }
}
