package com.campus.placement.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class HealthController {

    @GetMapping("/")
    public Map<String, Object> root() {
        return Map.of(
            "status", "online",
            "service", "Campus Placement Eligibility Dashboard API (Java 21 + Spring Boot)",
            "version", "2.0.0",
            "docs", "/docs",
            "health", "/health"
        );
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        return Map.of(
            "status", "healthy",
            "service", "placement-backend",
            "runtime", "Java 21 + Spring Boot 3.4"
        );
    }
}
