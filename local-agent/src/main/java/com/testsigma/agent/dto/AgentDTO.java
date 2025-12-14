/*
 * Copyright (C) 2024 Testsigma Technologies Inc.
 * All rights reserved.
 */

package com.testsigma.agent.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.util.Set;

/**
 * DTO representing the agent information sent to the local server.
 * Field names match what the Testsigma UI expects from the agent API.
 */
@Data
public class AgentDTO {

  /**
   * Unique identifier for the agent (UI expects "uniqueId")
   */
  private String uniqueId;

  /**
   * Whether the agent is enabled
   */
  private Boolean enabled = true;

  /**
   * Whether the agent is visible to all users
   */
  private Boolean visibleToAll = false;

  /**
   * Whether the agent is registered (UI expects "isRegistered")
   */
  @JsonProperty("isRegistered")
  private Boolean registered = false;

  /**
   * Host name of the agent machine
   */
  private String hostName;

  /**
   * IP address of the agent machine
   */
  private String ipAddress;

  /**
   * Operating system type
   */
  private String osType;

  /**
   * Operating system version
   */
  private String osVersion;

  /**
   * Agent version
   */
  private String agentVersion;

  /**
   * List of browsers installed on the agent machine
   */
  private Set<AgentBrowser> browserList;
}
