/*
 * Copyright (C) 2024 Testsigma Technologies Inc.
 * All rights reserved.
 */

package com.testsigma.agent.dto;

import lombok.Data;

import java.util.List;

/**
 * Request DTO for syncing agent details with the server.
 * Matches the server's AgentRequest format exactly.
 */
@Data
public class AgentSyncRequest {

  /**
   * Agent ID (database ID, not UUID)
   */
  private Long id;

  /**
   * Agent version
   */
  private String agentVersion;

  /**
   * Host name of the machine
   */
  private String hostName;

  /**
   * Agent title/name
   */
  private String title;

  /**
   * IP address
   */
  private String ipAddress;

  /**
   * OS type - must be one of: WINDOWS, MACOSX, LINUX
   */
  private String osType;

  /**
   * OS version
   */
  private String osVersion;

  /**
   * List of browsers installed on the machine
   */
  private List<AgentBrowser> browserList;
}
