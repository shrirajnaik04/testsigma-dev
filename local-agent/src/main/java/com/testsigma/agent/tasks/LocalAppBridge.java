/*
 * Copyright (C) 2024 Testsigma Technologies Inc.
 * All rights reserved.
 */

package com.testsigma.agent.tasks;

import com.fasterxml.jackson.core.type.TypeReference;
import com.testsigma.agent.config.LocalAgentConfig;
import com.testsigma.agent.http.LocalHttpClient;
import com.testsigma.agent.http.LocalServerURLBuilder;
import com.testsigma.automator.AppBridge;
import com.testsigma.automator.constants.AutomatorMessages;
import com.testsigma.automator.entity.*;
import com.testsigma.automator.exceptions.AutomatorException;
import com.testsigma.automator.http.HttpResponse;
import com.testsigma.automator.suggestion.entity.SuggestionEntity;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;

import java.util.List;

/**
 * LocalAppBridge - Implementation of AppBridge that communicates only with the
 * local server.
 * This bridge does NOT communicate with any Testsigma cloud services.
 * All test results and data are sent to and retrieved from the local Testsigma
 * server.
 */
@Service
@Log4j2
@RequiredArgsConstructor(onConstructor = @__(@Autowired))
public class LocalAppBridge implements AppBridge {

  private final LocalHttpClient httpClient;
  private final LocalAgentConfig agentConfig;

  @Override
  public void postEnvironmentResult(EnvironmentRunResult environmentRunResult) throws AutomatorException {
    try {
      String endpointUrl = LocalServerURLBuilder.environmentResultURL(environmentRunResult.getId());
      String authHeader = LocalHttpClient.BEARER + " " + agentConfig.getJwtApiKey();
      log.info("Sending environment run results to local server - " + endpointUrl);
      HttpResponse<String> response = httpClient.put(endpointUrl, environmentRunResult, null, authHeader);
      log.debug("Sent environment run results successfully - "
          + response.getStatusCode() + " - " + response.getResponseEntity());
    } catch (Exception e) {
      log.error(e.getMessage(), e);
      throw new AutomatorException(e.getMessage(), e);
    }
  }

  @Override
  public void postTestSuiteResult(TestSuiteResult testSuiteResult) throws AutomatorException {
    try {
      String authHeader = LocalHttpClient.BEARER + " " + agentConfig.getJwtApiKey();
      httpClient.put(LocalServerURLBuilder.testSuiteResultURL(testSuiteResult.getId()), testSuiteResult,
          null, authHeader);
    } catch (Exception e) {
      log.error(e.getMessage(), e);
      throw new AutomatorException(e.getMessage(), e);
    }
  }

  @Override
  public void postTestCaseResult(TestCaseResult testCaseResult) throws AutomatorException {
    try {
      String authHeader = LocalHttpClient.BEARER + " " + agentConfig.getJwtApiKey();
      httpClient.put(LocalServerURLBuilder.testCaseResultURL(testCaseResult.getId()), testCaseResult, null,
          authHeader);
    } catch (Exception e) {
      log.error(e.getMessage(), e);
      throw new AutomatorException(e.getMessage(), e);
    }
  }

  @Override
  public void updateEnvironmentResultData(TestDeviceResultRequest testDeviceResultRequest) throws AutomatorException {
    try {
      String url = LocalServerURLBuilder.environmentResultUpdateURL(testDeviceResultRequest.getId());
      String authHeader = LocalHttpClient.BEARER + " " + agentConfig.getJwtApiKey();
      HttpResponse<String> response = httpClient.put(url, testDeviceResultRequest, new TypeReference<>() {
      }, authHeader);
      log.info(response.getStatusCode() + " - " + response.getResponseText());
    } catch (Exception e) {
      log.error(e.getMessage(), e);
      throw new AutomatorException(e.getMessage(), e);
    }
  }

  @Override
  public void updateTestSuiteResultData(TestSuiteResultRequest testSuiteResultRequest) throws AutomatorException {
    try {
      String url = LocalServerURLBuilder.testSuiteResultUpdateURL(testSuiteResultRequest.getId());
      String authHeader = LocalHttpClient.BEARER + " " + agentConfig.getJwtApiKey();
      HttpResponse<String> response = httpClient.put(url, testSuiteResultRequest, new TypeReference<>() {
      }, authHeader);
      log.debug(response.getStatusCode() + " - " + response.getResponseText());
    } catch (Exception e) {
      log.error(e.getMessage(), e);
      throw new AutomatorException(e.getMessage(), e);
    }
  }

  @Override
  public void updateTestCaseResultData(TestCaseResultRequest testCaseResultRequest) throws AutomatorException {
    try {
      String url = LocalServerURLBuilder.testCaseResultUpdateURL(testCaseResultRequest.getId());
      String authHeader = LocalHttpClient.BEARER + " " + agentConfig.getJwtApiKey();
      HttpResponse<String> response = httpClient.put(url, testCaseResultRequest, new TypeReference<>() {
      }, authHeader);
      log.debug(response.getStatusCode() + " - " + response.getResponseText());
    } catch (Exception e) {
      log.error(e.getMessage(), e);
      throw new AutomatorException(e.getMessage(), e);
    }
  }

  @Override
  public TestCaseEntity getTestCase(Long environmentResultId, TestCaseEntity testCaseEntity) throws AutomatorException {
    try {
      MultiValueMap<String, String> queryParams = new LinkedMultiValueMap<>();

      if (StringUtils.isNotBlank(testCaseEntity.getTestDataSetName())) {
        queryParams.add("testDataSetName", testCaseEntity.getTestDataSetName());
      }
      queryParams.add("testCaseResultId", testCaseEntity.getTestCaseResultId().toString());
      queryParams.add("environmentResultId", environmentResultId.toString());
      String url = LocalServerURLBuilder.testCaseDetailsURL(testCaseEntity.getId(), queryParams);
      String authHeader = LocalHttpClient.BEARER + " " + agentConfig.getJwtApiKey();
      HttpResponse<TestCaseEntity> response = httpClient.get(url, new TypeReference<>() {
      }, authHeader);
      if (response.getStatusCode() > 200) {
        log.error("Error while fetching test case - " + response.getStatusCode());
      }
      return response.getResponseEntity();

    } catch (Exception e) {
      log.error(e.getMessage(), e);
      throw new AutomatorException(e.getMessage(), e);
    }
  }

  @Override
  public void updateElement(String name, ElementRequestEntity elementRequestEntity) throws AutomatorException {
    try {
      String authHeader = LocalHttpClient.BEARER + " " + agentConfig.getJwtApiKey();
      HttpResponse<ElementEntity> response = httpClient.put(LocalServerURLBuilder.elementURL(name),
          elementRequestEntity, new TypeReference<>() {
          }, authHeader);
      log.info("Element update response - " + response);
    } catch (Exception e) {
      log.error(e.getMessage(), e);
      throw new AutomatorException(e.getMessage(), e);
    }
  }

  @Override
  public String getRunTimeData(String variableName, Long environmentResultId, String sessionId)
      throws AutomatorException {
    try {
      MultiValueMap<String, String> queryParams = new LinkedMultiValueMap<>();
      queryParams.add("environmentResultId", environmentResultId.toString());
      queryParams.add("sessionId", sessionId);
      String url = LocalServerURLBuilder.runTimeDataURL(variableName, queryParams);
      String authHeader = LocalHttpClient.BEARER + " " + agentConfig.getJwtApiKey();
      HttpResponse<String> response = httpClient.get(url, new TypeReference<>() {
      }, authHeader);
      if (response.getStatusCode() == HttpStatus.NOT_FOUND.value()) {
        throw new AutomatorException(AutomatorMessages.getMessage(AutomatorMessages.EXCEPTION_INVALID_TESTDATA,
            variableName));
      }
      return response.getResponseEntity();
    } catch (Exception e) {
      log.error(e.getMessage(), e);
      throw new AutomatorException(e.getMessage(), e);
    }
  }

  @Override
  public void updateRunTimeData(Long environmentResultId, RuntimeEntity runtimeEntity) throws AutomatorException {
    try {
      MultiValueMap<String, String> queryParams = new LinkedMultiValueMap<>();
      queryParams.add("environmentResultId", environmentResultId.toString());
      String url = LocalServerURLBuilder.runTimeNewDataURL(queryParams);

      String authHeader = LocalHttpClient.BEARER + " " + agentConfig.getJwtApiKey();
      httpClient.put(url, runtimeEntity, null, authHeader);
    } catch (Exception e) {
      log.error(e.getMessage(), e);
      throw new AutomatorException(e.getMessage(), e);
    }
  }

  @Override
  public WebDriverSettingsDTO getWebDriverSettings(Long environmentResultId) throws AutomatorException {
    try {
      String authHeader = LocalHttpClient.BEARER + " " + agentConfig.getJwtApiKey();
      String url = LocalServerURLBuilder.capabilitiesURL(environmentResultId);
      HttpResponse<WebDriverSettingsDTO> response = httpClient.get(url, new TypeReference<>() {
      }, authHeader);
      if (response.getStatusCode() != HttpStatus.OK.value()) {
        throw new AutomatorException(response.getStatusMessage());
      }
      return response.getResponseEntity();
    } catch (Exception e) {
      log.error(e.getMessage(), e);
      throw new AutomatorException(e.getMessage(), e);
    }
  }

  @Override
  public String getDriverExecutablePath(String browserName, String browserVersion) throws AutomatorException {
    try {
      String authHeader = LocalHttpClient.BEARER + " " + agentConfig.getJwtApiKey();
      MultiValueMap<String, String> queryParams = new LinkedMultiValueMap<>();
      queryParams.add("browserName", browserName);
      queryParams.add("browserVersion", browserVersion);
      String url = LocalServerURLBuilder.driverExecutableURL(queryParams, agentConfig.getUuid());
      log.info("Fetching driver executable path from - " + url);
      HttpResponse<String> response = httpClient.get(url, new TypeReference<>() {
      }, authHeader);
      return response.getResponseEntity();
    } catch (Exception e) {
      log.error(e.getMessage(), e);
      throw new AutomatorException(e.getMessage(), e);
    }
  }

  @Override
  public List<SuggestionEntity> getSuggestions(Integer naturalTextActionId) throws AutomatorException {
    try {
      String authHeader = LocalHttpClient.BEARER + " " + agentConfig.getJwtApiKey();
      String url = LocalServerURLBuilder.suggestionsURL(Long.valueOf(naturalTextActionId));
      HttpResponse<List<SuggestionEntity>> response = httpClient.get(url, new TypeReference<>() {
      }, authHeader);
      return response.getResponseEntity();
    } catch (Exception e) {
      log.error(e.getMessage(), e);
      throw new AutomatorException(e.getMessage(), e);
    }
  }
}
