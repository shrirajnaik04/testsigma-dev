/*
 * Copyright (C) 2024 Testsigma Technologies Inc.
 * All rights reserved.
 */

package com.testsigma.agent.tasks;

import com.testsigma.agent.config.LocalAgentConfig;
import com.testsigma.agent.http.LocalHttpClient;
import com.testsigma.automator.AutomatorConfig;
import com.testsigma.automator.constants.ErrorCodes;
import com.testsigma.automator.constants.AutomatorMessages;
import com.testsigma.automator.entity.*;
import com.testsigma.automator.exceptions.AutomatorException;
import com.testsigma.automator.runners.ExecutionEnvironmentRunner;
import lombok.Setter;
import lombok.extern.log4j.Log4j2;
import org.apache.logging.log4j.ThreadContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

/**
 * Task that runs test plans locally.
 * This task communicates ONLY with the local Testsigma server.
 * No cloud communication is performed.
 */
@Log4j2
@Component
@Scope("prototype")
public class LocalTestPlanRunTask extends Thread {

  private final TestDeviceEntity environment;

  @Autowired
  private LocalHttpClient httpClient;

  @Autowired
  private LocalAgentConfig agentConfig;

  @Autowired
  private LocalAppBridge appBridge;

  @Setter
  private String requestId;

  @Setter
  private Runnable onCompleteCallback;

  private EnvironmentRunResult environmentRunResult;

  public LocalTestPlanRunTask(TestDeviceEntity environment) {
    this.environment = environment;
    this.requestId = ThreadContext.get("X-Request-Id");
  }

  @Override
  public void run() {
    try {
      ThreadContext.put("X-Request-Id", this.requestId);
      log.info("Starting local test plan execution...");
      log.info("Environment ID: {}", environment.getId());
      log.info("Environment Result ID: {}", environment.getEnvironmentResultId());

      beforeExecute();
      execute();
      afterExecute();

      log.info("Local test plan execution completed successfully");
    } catch (Exception e) {
      log.error("Error during local test plan execution: {}", e.getMessage(), e);
      handleExecutionError(e);
    } finally {
      cleanup();
    }
  }

  /**
   * Initialize the execution environment before running tests.
   */
  protected void beforeExecute() throws AutomatorException {
    log.info("Initializing execution environment...");

    // Initialize the environment run result
    environmentRunResult = new EnvironmentRunResult();
    environmentRunResult.setId(environment.getEnvironmentResultId());
    environmentRunResult.setStartTime(new java.sql.Timestamp(System.currentTimeMillis()));
    environmentRunResult.setResult(ResultConstant.QUEUED);

    // Set up the AutomatorConfig with our local app bridge
    AutomatorConfig.getInstance().setAppBridge(appBridge);

    log.info("Execution environment initialized");
  }

  /**
   * Execute the test plan.
   */
  protected void execute() throws Exception {
    log.info("Executing test plan...");

    ExecutionEnvironmentRunner runner = new ExecutionEnvironmentRunner(
        environment,
        environmentRunResult,
        null, // webHttpClient - we use our local bridge instead
        null // assetsHttpClient - we use our local bridge instead
    );

    environmentRunResult = runner.run();

    log.info("Test plan execution finished with result: {}", environmentRunResult.getResult());
  }

  /**
   * Post-execution tasks - send results to local server.
   */
  protected void afterExecute() throws AutomatorException {
    log.info("Sending execution results to local server...");

    environmentRunResult.setEndTime(new java.sql.Timestamp(System.currentTimeMillis()));

    // Post results to local server via our app bridge
    appBridge.postEnvironmentResult(environmentRunResult);

    log.info("Results sent successfully");
  }

  /**
   * Handle errors during execution.
   */
  private void handleExecutionError(Exception e) {
    try {
      if (environmentRunResult == null) {
        environmentRunResult = new EnvironmentRunResult();
        environmentRunResult.setId(environment.getEnvironmentResultId());
      }

      environmentRunResult.setResult(ResultConstant.ABORTED);
      environmentRunResult.setMessage(e.getMessage());
      environmentRunResult.setErrorCode(ErrorCodes.UNKNOWN_PROBLEM);
      environmentRunResult.setEndTime(new java.sql.Timestamp(System.currentTimeMillis()));

      appBridge.postEnvironmentResult(environmentRunResult);
    } catch (Exception ex) {
      log.error("Failed to report execution error: {}", ex.getMessage(), ex);
    }
  }

  /**
   * Cleanup resources after execution.
   */
  private void cleanup() {
    log.info("Cleaning up execution resources...");
    ThreadContext.clearAll();

    // Notify completion callback if set
    if (onCompleteCallback != null) {
      try {
        onCompleteCallback.run();
      } catch (Exception e) {
        log.error("Error in completion callback: {}", e.getMessage(), e);
      }
    }
  }
}
