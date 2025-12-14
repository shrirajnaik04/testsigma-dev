/*
 * Copyright (C) 2024 Testsigma Technologies Inc.
 * All rights reserved.
 */

package com.testsigma.agent;

import com.testsigma.agent.services.SystemTrayService;
import lombok.extern.log4j.Log4j2;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.awt.*;

/**
 * Main entry point for the Testsigma Local Agent.
 * 
 * This agent is designed to communicate ONLY with the local Testsigma server.
 * It does NOT connect to any Testsigma cloud services.
 * 
 * The agent:
 * - Registers itself with the local server on startup
 * - Polls the local server for test executions
 * - Runs tests on the local machine
 * - Reports results back to the local server
 * - Shows a system tray icon for status and quick actions
 */
@Log4j2
@EnableScheduling
@SpringBootApplication
public class LocalAgentApplication {

  public static void main(String[] args) {
    // Set system property to allow headless mode fallback
    if (GraphicsEnvironment.isHeadless()) {
      log.info("Running in headless mode - no GUI will be displayed");
    } else {
      // Enable system tray support on Windows
      System.setProperty("java.awt.headless", "false");
    }

    log.info("Starting Testsigma Local Agent...");
    log.info("This agent communicates ONLY with the local Testsigma server.");
    log.info("No cloud communication will be performed.");

    try {
      ConfigurableApplicationContext context = SpringApplication.run(LocalAgentApplication.class, args);

      // Update system tray status to running
      try {
        SystemTrayService trayService = context.getBean(SystemTrayService.class);
        trayService.setRunning();
        if (trayService.isAvailable()) {
          log.info("System tray icon is now visible");
        }
      } catch (Exception e) {
        log.debug("System tray service not available: {}", e.getMessage());
      }

      log.info("Testsigma Local Agent started successfully");
    } catch (Exception e) {
      log.error("Failed to start Local Agent: {}", e.getMessage(), e);
      System.exit(1);
    }
  }
}
