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
 * REST Controller for server-to-agent API (v1).
 * This implements the endpoints that the Testsigma server expects to call on
 * the agent.
 * Matches the API pattern: /api/v1/{uuid}/...
 */
@Log4j2
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor(onConstructor = @__(@Autowired))
public class AgentApiV1Controller {

  private final LocalAgentConfig agentConfig;
  private final LocalBrowserService browserService;

  /**
   * Registration endpoint - called by the Testsigma server to register this
   * agent.
   * The server sends the JWT API key for future authentication.
   * 
   * URL pattern: PUT /api/v1/{uuid}/register?jwtApiKey={key}
   */
  @PutMapping("/{uuid}/register")
  public ResponseEntity<Map<String, Object>> registerAgent(
      @PathVariable("uuid") String uuid,
      @RequestParam("jwtApiKey") String jwtApiKey) {

    log.info("Received registration request from server for UUID: {}", uuid);
    log.info("JWT API Key received: {}", jwtApiKey != null ? "yes (length=" + jwtApiKey.length() + ")" : "no");

    // Update agent configuration with the UUID and JWT key from server
    agentConfig.setUuid(uuid);
    agentConfig.markAsRegistered(jwtApiKey);

    Map<String, Object> response = new HashMap<>();
    response.put("status", "registered");
    response.put("uuid", uuid);
    response.put("hostName", LocalAgentService.getComputerName());
    response.put("ipAddress", NetworkUtil.getCurrentIpAddress());
    response.put("osType", getOsType());
    response.put("osVersion", LocalAgentService.getOsVersion());
    response.put("agentVersion", agentConfig.getAgentVersion());

    log.info("Agent registered successfully with UUID: {}", uuid);

    return ResponseEntity.ok(response);
  }

  /**
   * Get agent info endpoint - called by the UI directly.
   * URL pattern: GET /api/v1/agent/agent_info
   */
  @GetMapping("/agent/agent_info")
  public ResponseEntity<AgentDTO> getAgentInfo() {
    log.debug("Agent info requested");

    AgentDTO agentDTO = new AgentDTO();
    agentDTO.setUniqueId(agentConfig.getUuid());
    agentDTO.setHostName(LocalAgentService.getComputerName());
    agentDTO.setIpAddress(NetworkUtil.getCurrentIpAddress());
    agentDTO.setOsType(getOsType());
    agentDTO.setOsVersion(LocalAgentService.getOsVersion());
    agentDTO.setAgentVersion(agentConfig.getAgentVersion());
    agentDTO.setBrowserList(browserService.getBrowserList());
    agentDTO.setRegistered(agentConfig.getJwtApiKey() != null && !agentConfig.getJwtApiKey().isEmpty());
    agentDTO.setEnabled(true);
    agentDTO.setVisibleToAll(false);

    return ResponseEntity.ok(agentDTO);
  }

  /**
   * Delete/unregister agent endpoint.
   * URL pattern: DELETE /api/v1/agent/{uuid}
   */
  @DeleteMapping("/agent/{uuid}")
  public ResponseEntity<Void> deleteAgent(@PathVariable("uuid") String uuid) {
    log.info("Received delete request for agent UUID: {}", uuid);

    // Reset agent registration
    agentConfig.setRegistered(false);
    agentConfig.setJwtApiKey(null);
    agentConfig.saveConfig();

    log.info("Agent unregistered successfully");
    return ResponseEntity.ok().build();
  }

  /**
   * Get list of browsers installed on this agent.
   * URL pattern: GET /api/v1/agent/browsers
   */
  @GetMapping("/agent/browsers")
  public ResponseEntity<Set<AgentBrowser>> getBrowsers() {
    return ResponseEntity.ok(browserService.getBrowserList());
  }

  /**
   * Get OS type string.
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
