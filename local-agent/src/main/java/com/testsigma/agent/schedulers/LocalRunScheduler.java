/*
 * Copyright (C) 2024 Testsigma Technologies Inc.
 * All rights reserved.
 */

package com.testsigma.agent.schedulers;

import com.fasterxml.jackson.core.type.TypeReference;
import com.testsigma.agent.config.LocalAgentConfig;
import com.testsigma.agent.dto.AgentDTO;
import com.testsigma.agent.dto.AgentSyncRequest;
import com.testsigma.agent.dto.ExecutionDTO;
import com.testsigma.agent.http.LocalHttpClient;
import com.testsigma.agent.http.LocalServerURLBuilder;
import com.testsigma.agent.services.LocalAgentService;
import com.testsigma.agent.services.LocalBrowserService;
import com.testsigma.agent.tasks.LocalTestPlanRunTask;
import com.testsigma.agent.utils.NetworkUtil;
import com.testsigma.automator.entity.TestDeviceEntity;
import com.testsigma.automator.http.HttpResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.apache.http.Header;
import org.apache.logging.log4j.ThreadContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Scheduler that polls the local server for test executions.
 * This scheduler ONLY communicates with the local Testsigma server.
 */
@Component
@Log4j2
@RequiredArgsConstructor(onConstructor = @__(@Autowired))
public class LocalRunScheduler {

  private final LocalHttpClient httpClient;
  private final LocalAgentConfig agentConfig;
  private final LocalBrowserService browserService;
  private final ApplicationContext applicationContext;

  // Track environment result IDs that are currently being executed to prevent
  // duplicate executions
  private final Set<Long> executingEnvironments = ConcurrentHashMap.newKeySet();

  /**
   * Scheduled task to poll for executions from the local server.
   * Runs every 3 seconds.
   */
  @Scheduled(fixedDelayString = "${agent.poll.interval:3000}")
  public void pollForExecutions() {
    try {
      Thread.currentThread().setName("LocalRunScheduler");

      if (!agentConfig.getRegistered()) {
        // Wait for server to register us via /api/v1/{uuid}/register endpoint
        log.debug("Agent not yet registered. Waiting for server registration...");
        return;
      }

      String authHeader = LocalHttpClient.BEARER + " " + agentConfig.getJwtApiKey();
      HttpResponse<ExecutionDTO> response = httpClient.get(LocalServerURLBuilder.executionURL(agentConfig.getUuid()),
          new TypeReference<>() {
          }, authHeader);

      if (response.getStatusCode() == HttpStatus.OK.value()) {
        ExecutionDTO executionDTO = response.getResponseEntity();
        if (executionDTO != null) {
          setRequestId(response);
          startExecution(executionDTO.getEnvironment());
        }
      } else if (response.getStatusCode() == HttpStatus.NOT_FOUND.value()) {
        log.debug("No executions in queue for this agent");
      } else {
        log.error("Failed to fetch executions from local server. Response code - "
            + response.getStatusCode());
      }
    } catch (Exception e) {
      log.error("Error polling for executions: {}", e.getMessage(), e);
    }
  }

  /**
   * Scheduled task to sync agent details with the local server.
   * Runs every 60 seconds.
   */
  @Scheduled(fixedDelayString = "${agent.sync.interval:60000}")
  public void syncAgentDetails() {
    try {
      if (!agentConfig.getRegistered()) {
        return;
      }

      log.debug("Syncing agent details with local server...");

      // Use AgentSyncRequest which matches server's AgentRequest format
      AgentSyncRequest syncRequest = new AgentSyncRequest();
      syncRequest.setAgentVersion(agentConfig.getAgentVersion());
      syncRequest.setHostName(LocalAgentService.getComputerName());
      syncRequest.setTitle(LocalAgentService.getComputerName()); // Title same as hostname
      syncRequest.setIpAddress(NetworkUtil.getCurrentIpAddress());
      syncRequest.setOsType(getOsType());
      syncRequest.setOsVersion(LocalAgentService.getOsVersion());
      syncRequest.setBrowserList(new ArrayList<>(browserService.getBrowserList()));

      String authHeader = LocalHttpClient.BEARER + " " + agentConfig.getJwtApiKey();
      HttpResponse<AgentDTO> response = httpClient.put(
          LocalServerURLBuilder.agentURL(agentConfig.getUuid()),
          syncRequest,
          new TypeReference<>() {
          },
          authHeader);

      if (response.getStatusCode() == HttpStatus.OK.value()) {
        log.debug("Successfully synced agent details");
      } else {
        log.warn("Failed to sync agent details. Response code - " + response.getStatusCode());
      }
    } catch (Exception e) {
      log.error("Error syncing agent details: {}", e.getMessage(), e);
    }
  }

  /**
   * Start execution for the given test device entity.
   * Prevents duplicate executions by tracking currently executing environments.
   */
  private void startExecution(TestDeviceEntity testDeviceEntity) {
    if (testDeviceEntity != null) {
      Long environmentResultId = testDeviceEntity.getEnvironmentResultId();

      // Check if this environment is already being executed
      if (executingEnvironments.contains(environmentResultId)) {
        log.debug("Environment Result ID [" + environmentResultId
            + "] is already being executed. Skipping duplicate execution.");
        return;
      }

      // Add to tracking set before starting execution
      executingEnvironments.add(environmentResultId);

      log.info("Starting execution for Environment ID - " + testDeviceEntity.getId()
          + ", Environment Result ID - " + environmentResultId);

      LocalTestPlanRunTask task = applicationContext.getBean(LocalTestPlanRunTask.class, testDeviceEntity);
      task.setName("LocalExecutionTask - Environment Result ID [" + environmentResultId + "]");

      // Set a callback to remove from tracking when execution completes
      task.setOnCompleteCallback(() -> {
        executingEnvironments.remove(environmentResultId);
        log.debug(
            "Execution completed for Environment Result ID [" + environmentResultId + "]. Removed from tracking.");
      });

      task.start();
    } else {
      log.debug("No executions in queue...");
    }
  }

  /**
   * Set request ID from response headers for logging correlation.
   */
  private void setRequestId(HttpResponse<ExecutionDTO> response) {
    if (response.getResponseHeaders() != null && response.getResponseHeaders().length > 0) {
      for (Header header : response.getResponseHeaders()) {
        if ("X-Request-Id".equals(header.getName())) {
          ThreadContext.put("X-Request-Id", header.getValue());
          break;
        }
      }
    }
  }

  /**
   * Get OS type string.
   */
  private String getOsType() {
    if (LocalAgentService.isWindows()) {
      return "WINDOWS";
    } else if (LocalAgentService.isMac()) {
      return "MACOSX";
    } else if (LocalAgentService.isLinux()) {
      return "LINUX";
    }
    return "UNKNOWN";
  }
}
