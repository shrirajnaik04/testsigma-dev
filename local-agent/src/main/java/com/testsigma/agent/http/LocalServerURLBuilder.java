/*
 * Copyright (C) 2024 Testsigma Technologies Inc.
 * All rights reserved.
 */

package com.testsigma.agent.http;

import com.testsigma.agent.config.LocalAgentConfig;
import lombok.extern.log4j.Log4j2;
import org.springframework.stereotype.Component;
import org.springframework.util.MultiValueMap;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * URL Builder for the local agent.
 * All URLs point to the local Testsigma server only.
 * No cloud URLs are generated.
 */
@Log4j2
@Component
public class LocalServerURLBuilder {

  private static LocalAgentConfig agentConfig;

  public LocalServerURLBuilder(LocalAgentConfig config) {
    LocalServerURLBuilder.agentConfig = config;
  }

  /**
   * Gets the base URL for all API calls (local server only)
   */
  private static String getBaseUrl() {
    return agentConfig.getLocalServerUrl();
  }

  /**
   * Agent registration URL
   */
  public static String agentRegistrationURL() {
    return getBaseUrl() + "/api/agents/register";
  }

  /**
   * Agent details URL
   */
  public static String agentURL(String uuid) {
    return getBaseUrl() + "/api/agents/" + uuid;
  }

  /**
   * Get execution queue for the agent
   */
  public static String executionURL(String uuid) {
    return getBaseUrl() + "/api/agents/" + uuid + "/execution";
  }

  /**
   * Register local agent URL
   */
  public static String registerLocalAgentURL(String hostName, String localServerUrl) {
    return getBaseUrl() + "/api/agents/local/register?hostName=" + hostName;
  }

  /**
   * Environment/Test Device result URL
   */
  public static String environmentResultURL(Long id) {
    return getBaseUrl() + "/api/agents/test_device_results/" + id;
  }

  /**
   * Environment/Test Device result update URL
   */
  public static String environmentResultUpdateURL(Long id) {
    return getBaseUrl() + "/api/agents/test_device_results/" + id + "/result";
  }

  /**
   * Test suite result URL
   */
  public static String testSuiteResultURL(Long id) {
    return getBaseUrl() + "/api/agents/test_suite_results/" + id;
  }

  /**
   * Test suite result update URL
   */
  public static String testSuiteResultUpdateURL(Long id) {
    return getBaseUrl() + "/api/agents/test_suite_results/" + id + "/result";
  }

  /**
   * Test case result URL
   */
  public static String testCaseResultURL(Long id) {
    return getBaseUrl() + "/api/agents/test_case_results/" + id;
  }

  /**
   * Test case result update URL
   */
  public static String testCaseResultUpdateURL(Long id) {
    return getBaseUrl() + "/api/agents/test_case_results/" + id + "/result";
  }

  /**
   * Test case details URL
   */
  public static String testCaseDetailsURL(Long id, MultiValueMap<String, String> queryParams) {
    return buildUrlWithParams(getBaseUrl() + "/api/agents/test_case/" + id, queryParams);
  }

  /**
   * Element URL
   */
  public static String elementURL(String name) {
    return getBaseUrl() + "/api/agents/elements/" + name;
  }

  /**
   * Runtime data URL
   */
  public static String runTimeDataURL(String variableName, MultiValueMap<String, String> queryParams) {
    return buildUrlWithParams(getBaseUrl() + "/api/agents/run_time_data/" + variableName, queryParams);
  }

  /**
   * Runtime new data URL
   */
  public static String runTimeNewDataURL(MultiValueMap<String, String> queryParams) {
    return buildUrlWithParams(getBaseUrl() + "/api/agents/run_time_data/variable", queryParams);
  }

  /**
   * WebDriver settings/capabilities URL
   */
  public static String capabilitiesURL(Long environmentResultId) {
    return getBaseUrl() + "/api/agents/webdriver-settings/capabilities/" + environmentResultId;
  }

  /**
   * WebDriver settings URL
   */
  public static String webDriverSettingsURL() {
    return getBaseUrl() + "/api/agents/webdriver-settings";
  }

  /**
   * Driver executable URL
   */
  public static String driverExecutableURL(MultiValueMap<String, String> queryParams, String uuid) {
    return buildUrlWithParams(getBaseUrl() + "/api/agents/" + uuid + "/driver/executable_path", queryParams);
  }

  /**
   * Suggestions URL
   */
  public static String suggestionsURL(Long naturalTextActionId) {
    return getBaseUrl() + "/api/agents/suggestions/" + naturalTextActionId;
  }

  /**
   * Mobile session URL
   */
  public static String mobileSessionURL(String uuid, Long id) {
    return getBaseUrl() + "/api/agents/mobile_inspections/" + uuid + "/" + id;
  }

  /**
   * Web server certificate URL - for local HTTPS
   */
  public static String webServerCertificateFetchURL() {
    return getBaseUrl() + "/api/agents/certificate";
  }

  /**
   * Screenshots upload URL
   */
  public static String screenshotsUploadURL(String screenshotName) {
    return getBaseUrl() + "/api/agents/screenshots/" + screenshotName;
  }

  /**
   * Logs upload URL
   */
  public static String logsUploadURL(String logName) {
    return getBaseUrl() + "/api/agents/logs/" + logName;
  }

  /**
   * Helper method to build URL with query parameters
   */
  private static String buildUrlWithParams(String baseUrl, MultiValueMap<String, String> queryParams) {
    if (queryParams == null || queryParams.isEmpty()) {
      return baseUrl;
    }
    return UriComponentsBuilder.fromUriString(baseUrl)
        .queryParams(queryParams)
        .build()
        .toUriString();
  }
}
