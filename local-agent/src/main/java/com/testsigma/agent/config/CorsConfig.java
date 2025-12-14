/*
 * Copyright (C) 2024 Testsigma Technologies Inc.
 * All rights reserved.
 */

package com.testsigma.agent.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;

import java.util.Arrays;
import java.util.Collections;

/**
 * CORS configuration to allow the Testsigma UI to communicate with the agent.
 * The UI runs on a different origin (localhost) and needs CORS headers.
 */
@Configuration
public class CorsConfig {

  @Bean
  public CorsFilter corsFilter() {
    CorsConfiguration config = new CorsConfiguration();

    // Allow all origins for local development
    config.setAllowedOriginPatterns(Collections.singletonList("*"));

    // Allow credentials (cookies, authorization headers)
    config.setAllowCredentials(true);

    // Allow all common HTTP methods
    config.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "DELETE", "OPTIONS", "PATCH"));

    // Allow all headers
    config.setAllowedHeaders(Arrays.asList("*"));

    // Expose headers that the UI might need
    config.setExposedHeaders(Arrays.asList(
        "Authorization",
        "Content-Type",
        "X-Requested-With",
        "Accept",
        "Origin",
        "Access-Control-Request-Method",
        "Access-Control-Request-Headers"));

    // Cache preflight response for 1 hour
    config.setMaxAge(3600L);

    UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
    source.registerCorsConfiguration("/**", config);

    return new CorsFilter(source);
  }
}
