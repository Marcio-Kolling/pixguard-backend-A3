
package com.pixguard.backend.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HealthController {

    @GetMapping("/api/public/health")
    public String verificarStatus() {
        return "PixGuard Backend Online!";
    }
}
