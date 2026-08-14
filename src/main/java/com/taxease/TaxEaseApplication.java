package com.taxease;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/**
 * Main Application Entry Point for TaxEase.
 * Personal Tax Management, Tax Estimation, Regime Comparison,
 * Document Management, and AI-Assisted Tax Explanation System.
 */
@SpringBootApplication
@EnableJpaAuditing
public class TaxEaseApplication {

    public static void main(String[] args) {
        SpringApplication.run(TaxEaseApplication.class, args);
    }
}
