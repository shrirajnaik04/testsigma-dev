/*
 * Copyright (C) 2024 Testsigma Technologies Inc.
 * All rights reserved.
 */

package com.testsigma.agent.controllers;

import com.testsigma.agent.config.LocalAgentConfig;
import com.testsigma.agent.dto.AgentBrowser;
import com.testsigma.agent.dto.AgentDTO;
import com.testsigma.agent.services.LocalAgentService;
import com.testsigma.agent.services.LocalBrowserService;
import com.testsigma.agent.utils.NetworkUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * REST Controller for agent status and management.
 * Provides endpoints to check agent health, status, and configuration.
 */
@Log4j2
@RestController
@RequestMapping("/api/agent")
@RequiredArgsConstructor(onConstructor = @__(@Autowired))
public class LocalAgentController {

  private final LocalAgentConfig agentConfig;
  private final LocalBrowserService browserService;

  /**
   * Health check endpoint
   */
  @GetMapping("/health")
  public ResponseEntity<Map<String, Object>> health() {
    Map<String, Object> health = new HashMap<>();
    health.put("status", "UP");
    health.put("agent", "Testsigma Local Agent");
    health.put("version", agentConfig.getAgentVersion());
    health.put("timestamp", System.currentTimeMillis());
    return ResponseEntity.ok(health);
  }

  /**
   * Get agent status
   */
  @GetMapping("/status")
  public ResponseEntity<Map<String, Object>> status() {
    Map<String, Object> status = new HashMap<>();
    status.put("uuid", agentConfig.getUuid());
    status.put("registered", agentConfig.getRegistered());
    status.put("version", agentConfig.getAgentVersion());
    status.put("localServerUrl", agentConfig.getLocalServerUrl());
    status.put("hostName", LocalAgentService.getComputerName());
    status.put("ipAddress", NetworkUtil.getCurrentIpAddress());
    status.put("osName", LocalAgentService.getOsName());
    status.put("osVersion", LocalAgentService.getOsVersion());
    return ResponseEntity.ok(status);
  }

  /**
   * Get agent information (for local server)
   */
  @GetMapping("/info")
  public ResponseEntity<AgentDTO> info() {
    AgentDTO agentDTO = new AgentDTO();
    agentDTO.setUniqueId(agentConfig.getUuid());
    agentDTO.setHostName(LocalAgentService.getComputerName());
    agentDTO.setIpAddress(NetworkUtil.getCurrentIpAddress());
    agentDTO.setOsType(getOsType());
    agentDTO.setOsVersion(LocalAgentService.getOsVersion());
    agentDTO.setAgentVersion(agentConfig.getAgentVersion());
    agentDTO.setBrowserList(browserService.getBrowserList());
    return ResponseEntity.ok(agentDTO);
  }

  /**
   * Get list of installed browsers
   */
  @GetMapping("/browsers")
  public ResponseEntity<Set<AgentBrowser>> browsers() {
    return ResponseEntity.ok(browserService.getBrowserList());
  }

  /**
   * Force refresh browser detection
   */
  @PostMapping("/browsers/refresh")
  public ResponseEntity<Set<AgentBrowser>> refreshBrowsers() {
    log.info("Refreshing browser list...");
    browserService.initialize();
    return ResponseEntity.ok(browserService.getBrowserList());
  }

  /**
   * Get configuration (non-sensitive)
   */
  @GetMapping("/config")
  public ResponseEntity<Map<String, Object>> config() {
    Map<String, Object> config = new HashMap<>();
    config.put("localServerUrl", agentConfig.getLocalServerUrl());
    config.put("httpPort", agentConfig.getHttpPort());
    config.put("dataDir", agentConfig.getDataDir());
    config.put("registered", agentConfig.getRegistered());
    return ResponseEntity.ok(config);
  }

  /**
   * Get OS type string
   */
  private String getOsType() {
    if (LocalAgentService.isWindows()) {
      return "WINDOWS";
    } else if (LocalAgentService.isMac()) {
      return "MAC";
    } else if (LocalAgentService.isLinux()) {
      return "LINUX";
    }
    return "UNKNOWN";
  }
}
