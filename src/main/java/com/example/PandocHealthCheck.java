package com.example;

import com.codahale.metrics.health.HealthCheck;

public class PandocHealthCheck extends HealthCheck {
    @Override
    protected Result check() throws Exception {
        try {
            Process process = Runtime.getRuntime().exec("pandoc --version");
            int exitCode = process.waitFor();
            
            if (exitCode == 0) {
                return Result.healthy();
            } else {
                return Result.unhealthy("Pandoc is not available");
            }
        } catch (Exception e) {
            return Result.unhealthy("Pandoc check failed: " + e.getMessage());
        }
    }
}