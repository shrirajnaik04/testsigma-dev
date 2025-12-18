/*
 * Copyright (C) 2024 Testsigma Technologies Inc.
 * All rights reserved.
 */

package com.testsigma.agent.services;

import com.testsigma.agent.config.LocalAgentConfig;
import dorkbox.systemTray.MenuItem;
import dorkbox.systemTray.SystemTray;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import javax.annotation.PreDestroy;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.io.InputStream;
import java.net.URI;

/**
 * Service to manage the system tray icon for the local agent.
 * Provides visual feedback and quick actions for the agent.
 */
@Service
@Log4j2
public class SystemTrayService {

  private final LocalAgentConfig agentConfig;
  private SystemTray systemTray;
  private boolean isHeadless = false;
  private AgentStatus currentStatus = AgentStatus.STOPPED;

  public enum AgentStatus {
    STOPPED("Stopped"),
    STARTING("Starting..."),
    RUNNING("Running"),
    STOPPING("Stopping...");

    private final String displayName;

    AgentStatus(String displayName) {
      this.displayName = displayName;
    }

    public String getDisplayName() {
      return displayName;
    }
  }

  @Autowired
  public SystemTrayService(LocalAgentConfig agentConfig) {
    this.agentConfig = agentConfig;
  }

  @PostConstruct
  public void initialize() {
    if (GraphicsEnvironment.isHeadless()) {
      log.info("Running in headless mode - System tray not available");
      isHeadless = true;
      return;
    }

    try {
      log.info("Initializing System Tray...");
      systemTray = SystemTray.get();

      if (systemTray == null) {
        log.warn("System tray is not supported on this platform");
        isHeadless = true;
        return;
      }

      // Set the tray icon
      InputStream iconStream = getClass().getClassLoader().getResourceAsStream("icons/tray_icon.png");
      if (iconStream != null) {
        systemTray.setImage(iconStream);
      } else {
        log.warn("Tray icon not found, using default");
      }

      // Set initial status
      setStatus(AgentStatus.STARTING);

      // Add menu items
      setupMenu();

      log.info("System Tray initialized successfully");
    } catch (Throwable e) {
      // Catch Throwable to handle both Exception and Error (including
      // IllegalAccessError)
      log.warn("Failed to initialize System Tray: {} - Agent will continue without tray icon", e.getMessage());
      isHeadless = true;
      systemTray = null;
    }
  }

  private void setupMenu() {
    if (systemTray == null)
      return;

    // Open Dashboard menu item
    systemTray.getMenu().add(new MenuItem("Open Dashboard", (ActionEvent e) -> {
      log.info("Opening Testsigma dashboard...");
      openDashboard();
    }));

    // Status info (non-clickable, just for display)
    String agentUuid = agentConfig.getUuid();
    if (agentUuid != null && !agentUuid.isEmpty()) {
      systemTray.getMenu()
          .add(new MenuItem("Agent: " + agentUuid.substring(0, Math.min(8, agentUuid.length())) + "..."));
    }

    // Separator
    systemTray.getMenu().add(new dorkbox.systemTray.Separator());

    // Quit menu item
    systemTray.getMenu().add(new MenuItem("Quit", (ActionEvent e) -> {
      log.info("Quit requested from system tray");
      setStatus(AgentStatus.STOPPING);
      System.exit(0);
    }));
  }

  private void openDashboard() {
    try {
      String dashboardUrl = agentConfig.getLocalServerUrl();
      if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
        Desktop.getDesktop().browse(new URI(dashboardUrl));
      } else {
        // Try platform-specific commands
        String os = System.getProperty("os.name").toLowerCase();
        Runtime rt = Runtime.getRuntime();
        if (os.contains("win")) {
          rt.exec("rundll32 url.dll,FileProtocolHandler " + dashboardUrl);
        } else if (os.contains("mac")) {
          rt.exec("open " + dashboardUrl);
        } else if (os.contains("nix") || os.contains("nux")) {
          rt.exec("xdg-open " + dashboardUrl);
        }
      }
    } catch (Exception e) {
      log.error("Failed to open dashboard: {}", e.getMessage(), e);
    }
  }

  /**
   * Update the agent status displayed in the system tray.
   */
  public void setStatus(AgentStatus status) {
    this.currentStatus = status;
    if (systemTray != null && !isHeadless) {
      String statusText = String.format("Testsigma Local Agent - %s", status.getDisplayName());
      systemTray.setStatus(statusText);
      log.debug("System tray status updated: {}", statusText);
    }
  }

  /**
   * Mark agent as running.
   */
  public void setRunning() {
    setStatus(AgentStatus.RUNNING);
  }

  /**
   * Mark agent as stopped.
   */
  public void setStopped() {
    setStatus(AgentStatus.STOPPED);
  }

  /**
   * Show a notification in the system tray.
   */
  public void showNotification(String title, String message) {
    if (systemTray != null && !isHeadless) {
      try {
        // Note: dorkbox SystemTray doesn't have direct notification support
        // The status update serves as the notification mechanism
        log.info("Notification: {} - {}", title, message);
      } catch (Exception e) {
        log.error("Failed to show notification: {}", e.getMessage());
      }
    }
  }

  @PreDestroy
  public void shutdown() {
    if (systemTray != null && !isHeadless) {
      log.info("Shutting down System Tray...");
      setStatus(AgentStatus.STOPPED);
      systemTray.shutdown();
    }
  }

  public boolean isAvailable() {
    return !isHeadless && systemTray != null;
  }

  public AgentStatus getCurrentStatus() {
    return currentStatus;
  }
}
