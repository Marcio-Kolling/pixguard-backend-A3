package com.pixguard.backend.controller;

import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HealthController {

    @GetMapping("/api/public/health")
    public Map<String, String> verificarStatus() {
        return Map.of("status", "healthy");
    }
}
