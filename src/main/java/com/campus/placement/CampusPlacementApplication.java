package com.campus.placement;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;

/**
 * Main entry point for the Campus Placement Intelligence Java backend.
 */
@SpringBootApplication
@EnableCaching
public class CampusPlacementApplication {

    public static void main(String[] args) {
        SpringApplication.run(CampusPlacementApplication.class, args);
    }
}
