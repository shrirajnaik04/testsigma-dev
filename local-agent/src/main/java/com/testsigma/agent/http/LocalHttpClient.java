/*
 * Copyright (C) 2024 Testsigma Technologies Inc.
 * All rights reserved.
 */

package com.testsigma.agent.http;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.testsigma.automator.http.HttpResponse;
import lombok.extern.log4j.Log4j2;
import org.apache.http.Header;
import org.apache.http.HttpHeaders;
import org.apache.http.client.config.RequestConfig;
import org.apache.http.client.methods.*;
import org.apache.http.entity.StringEntity;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClients;
import org.apache.http.message.BasicHeader;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * HTTP Client for the local agent.
 * This client communicates ONLY with the local Testsigma server.
 * No cloud endpoints are used.
 */
@Log4j2
@Component
public class LocalHttpClient {

  public static final String BEARER = "Bearer";
  private static final int TIMEOUT_SECONDS = 30;

  private final ObjectMapper objectMapper;
  private final CloseableHttpClient httpClient;

  public LocalHttpClient() {
    this.objectMapper = new ObjectMapper();
    this.objectMapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
    this.objectMapper.configure(SerializationFeature.FAIL_ON_EMPTY_BEANS, false);

    RequestConfig requestConfig = RequestConfig.custom()
        .setConnectTimeout(TIMEOUT_SECONDS * 1000)
        .setSocketTimeout(TIMEOUT_SECONDS * 1000)
        .setConnectionRequestTimeout(TIMEOUT_SECONDS * 1000)
        .build();

    this.httpClient = HttpClients.custom()
        .setDefaultRequestConfig(requestConfig)
        .build();
  }

  /**
   * Perform GET request
   */
  public <T> HttpResponse<T> get(String url, TypeReference<T> typeReference) throws IOException {
    return get(url, typeReference, null);
  }

  /**
   * Perform GET request with authorization header
   */
  public <T> HttpResponse<T> get(String url, TypeReference<T> typeReference, String authHeader) throws IOException {
    log.debug("GET request to: {}", url);
    HttpGet request = new HttpGet(url);
    setHeaders(request, authHeader);
    return execute(request, typeReference);
  }

  /**
   * Perform POST request
   */
  public <T> HttpResponse<T> post(String url, Object body, TypeReference<T> typeReference) throws IOException {
    return post(url, body, typeReference, null);
  }

  /**
   * Perform POST request with authorization header
   */
  public <T> HttpResponse<T> post(String url, Object body, TypeReference<T> typeReference, String authHeader)
      throws IOException {
    log.debug("POST request to: {}", url);
    HttpPost request = new HttpPost(url);
    setHeaders(request, authHeader);
    if (body != null) {
      String jsonBody = objectMapper.writeValueAsString(body);
      request.setEntity(new StringEntity(jsonBody, "UTF-8"));
    }
    return execute(request, typeReference);
  }

  /**
   * Perform PUT request
   */
  public <T> HttpResponse<T> put(String url, Object body, TypeReference<T> typeReference) throws IOException {
    return put(url, body, typeReference, null);
  }

  /**
   * Perform PUT request with authorization header
   */
  public <T> HttpResponse<T> put(String url, Object body, TypeReference<T> typeReference, String authHeader)
      throws IOException {
    log.debug("PUT request to: {}", url);
    HttpPut request = new HttpPut(url);
    setHeaders(request, authHeader);
    if (body != null) {
      String jsonBody = objectMapper.writeValueAsString(body);
      request.setEntity(new StringEntity(jsonBody, "UTF-8"));
    }
    return execute(request, typeReference);
  }

  /**
   * Perform DELETE request
   */
  public <T> HttpResponse<T> delete(String url, TypeReference<T> typeReference) throws IOException {
    return delete(url, typeReference, null);
  }

  /**
   * Perform DELETE request with authorization header
   */
  public <T> HttpResponse<T> delete(String url, TypeReference<T> typeReference, String authHeader) throws IOException {
    log.debug("DELETE request to: {}", url);
    HttpDelete request = new HttpDelete(url);
    setHeaders(request, authHeader);
    return execute(request, typeReference);
  }

  /**
   * Set common headers for requests
   */
  private void setHeaders(HttpRequestBase request, String authHeader) {
    request.setHeader(HttpHeaders.CONTENT_TYPE, "application/json");
    request.setHeader(HttpHeaders.ACCEPT, "application/json");
    if (authHeader != null && !authHeader.isEmpty()) {
      request.setHeader(HttpHeaders.AUTHORIZATION, authHeader);
    }
  }

  /**
   * Execute HTTP request and return response
   */
  private <T> HttpResponse<T> execute(HttpRequestBase request, TypeReference<T> typeReference) throws IOException {
    try (CloseableHttpResponse response = httpClient.execute(request)) {
      HttpResponse<T> httpResponse = new HttpResponse<>(response, typeReference);
      return httpResponse;
    } catch (Exception e) {
      log.error("HTTP request failed: {}", e.getMessage(), e);
      throw new IOException("HTTP request failed: " + e.getMessage(), e);
    }
  }

  /**
   * Get default headers for local server communication
   */
  public List<Header> getDefaultHeaders() {
    List<Header> headers = new ArrayList<>();
    headers.add(new BasicHeader(HttpHeaders.CONTENT_TYPE, "application/json"));
    headers.add(new BasicHeader(HttpHeaders.ACCEPT, "application/json"));
    return headers;
  }
}
