package com.demo.chatbot.service;

import com.demo.chatbot.model.AppUser;
import com.demo.chatbot.repository.AppUserRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AppUserService {
    private final AppUserRepository repo;

    public AppUserService(AppUserRepository repo) {
        this.repo = repo;
    }

    public List<AppUser> all() {
        return repo.findAll();
    }

    public java.util.Optional<AppUser> findById(Long id) {
        return repo.findById(id);
    }
}
