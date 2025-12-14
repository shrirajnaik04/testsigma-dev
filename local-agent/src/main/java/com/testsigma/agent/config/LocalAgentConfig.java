/*
 * Copyright (C) 2024 Testsigma Technologies Inc.
 * All rights reserved.
 */

package com.testsigma.agent.config;

import lombok.Data;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.Properties;
import java.util.UUID;

/**
 * Configuration class for the local agent.
 * This agent only communicates with the local Testsigma server.
 * No cloud communication is performed.
 */
@Data
@Log4j2
@Component
@Configuration
public class LocalAgentConfig {

  @Value("${local.server.url:http://localhost:9090}")
  private String localServerUrl;

  @Value("${agent.uuid:}")
  private String uuid;

  @Value("${agent.version:1.0.0}")
  private String agentVersion;

  @Value("${agent.data.dir:${user.home}/.testsigma-local-agent}")
  private String dataDir;

  @Value("${agent.http.port:9393}")
  private Integer httpPort;

  @Value("${agent.registered:false}")
  private Boolean registered;

  private String jwtApiKey;
  private String configFilePath;

  @PostConstruct
  public void init() {
    this.configFilePath = dataDir + File.separator + "agent.properties";
    ensureDataDirExists();
    loadConfig();

    // Auto-generate UUID if not set
    if (uuid == null || uuid.isEmpty()) {
      uuid = UUID.randomUUID().toString();
      saveConfig();
    }

    log.info("Local Agent Configuration initialized:");
    log.info("  Server URL: {}", localServerUrl);
    log.info("  Agent UUID: {}", uuid);
    log.info("  Agent Version: {}", agentVersion);
    log.info("  Data Directory: {}", dataDir);
  }

  private void ensureDataDirExists() {
    File dir = new File(dataDir);
    if (!dir.exists()) {
      boolean created = dir.mkdirs();
      if (created) {
        log.info("Created data directory: {}", dataDir);
      }
    }
  }

  public void loadConfig() {
    File configFile = new File(configFilePath);
    if (configFile.exists()) {
      try (FileInputStream fis = new FileInputStream(configFile)) {
        Properties props = new Properties();
        props.load(fis);

        if (props.containsKey("agent.uuid")) {
          this.uuid = props.getProperty("agent.uuid");
        }
        if (props.containsKey("agent.registered")) {
          this.registered = Boolean.parseBoolean(props.getProperty("agent.registered"));
        }
        if (props.containsKey("agent.jwt.api.key")) {
          this.jwtApiKey = props.getProperty("agent.jwt.api.key");
        }

        log.info("Loaded agent configuration from {}", configFilePath);
      } catch (IOException e) {
        log.error("Failed to load agent configuration: {}", e.getMessage());
      }
    }
  }

  public void saveConfig() {
    try {
      Properties props = new Properties();
      props.setProperty("agent.uuid", uuid != null ? uuid : "");
      props.setProperty("agent.registered", String.valueOf(registered));
      if (jwtApiKey != null) {
        props.setProperty("agent.jwt.api.key", jwtApiKey);
      }

      try (FileOutputStream fos = new FileOutputStream(configFilePath)) {
        props.store(fos, "Testsigma Local Agent Configuration");
      }

      log.info("Saved agent configuration to {}", configFilePath);
    } catch (IOException e) {
      log.error("Failed to save agent configuration: {}", e.getMessage());
    }
  }

  /**
   * Gets the JWT API key for authentication with the local server.
   * The local agent generates and manages its own authentication.
   */
  public String getJwtApiKey() {
    return jwtApiKey != null ? jwtApiKey : "";
  }

  /**
   * Mark the agent as registered with the local server.
   */
  public void markAsRegistered(String jwtKey) {
    this.registered = true;
    this.jwtApiKey = jwtKey;
    saveConfig();
  }

  /**
   * Returns the base URL for the local Testsigma server.
   * This is the only server this agent communicates with.
   */
  public String getServerBaseUrl() {
    return localServerUrl;
  }
}
