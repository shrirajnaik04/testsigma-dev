/*
 * Copyright (C) 2024 Testsigma Technologies Inc.
 * All rights reserved.
 */

package com.testsigma.agent.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO representing a browser installed on the agent machine.
 * Matches server's AgentBrowserRequest format.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AgentBrowser {

  /**
   * Browser type (CHROME, FIREFOX, EDGE, SAFARI)
   */
  private String name;

  /**
   * Browser display name
   */
  private String displayName;

  /**
   * Browser version
   */
  private String version;

  /**
   * Architecture (32 or 64 bit)
   */
  private Integer arch;

  /**
   * Major version number (required by server)
   */
  private Integer majorVersion;

  public AgentBrowser(String name, String displayName, String version, Integer arch) {
    this.name = name;
    this.displayName = displayName;
    this.version = version;
    this.arch = arch;
    // Extract major version from version string
    this.majorVersion = extractMajorVersion(version);
  }

  private Integer extractMajorVersion(String version) {
    if (version == null || version.isEmpty()) {
      return 0;
    }
    try {
      String[] parts = version.split("\\.");
      return Integer.parseInt(parts[0]);
    } catch (Exception e) {
      return 0;
    }
  }
}
