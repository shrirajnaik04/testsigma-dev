package com.testsigma.controller.recorder;

import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * This controller creates alias endpoints to support the Chrome extension's API
 * paths.
 * The extension uses paths like /os_recorder/elements but the server uses
 * /os_recorder/ui_identifiers.
 * This controller forwards those requests to the correct endpoints.
 */
@RestController
@Log4j2
@RequiredArgsConstructor
public class RecorderAliasController {

  /**
   * Forward /os_recorder/nlp_templates/** to /os_recorder/v2/nlp_templates/**
   */
  @RequestMapping(path = "/os_recorder/nlp_templates/**", produces = MediaType.APPLICATION_JSON_VALUE)
  public void nlpTemplatesAlias(HttpServletRequest request, HttpServletResponse response)
      throws IOException, ServletException {
    String path = request.getRequestURI().replace("/os_recorder/nlp_templates", "/os_recorder/v2/nlp_templates");
    log.debug("Forwarding nlp_templates request from {} to: {}", request.getRequestURI(), path);
    request.getRequestDispatcher(path).forward(request, response);
  }

  /**
   * Forward /os_recorder/test_steps/** to /os_recorder/v2/test_steps/**
   */
  @RequestMapping(path = "/os_recorder/test_steps/**", produces = MediaType.APPLICATION_JSON_VALUE)
  public void testStepsAlias(HttpServletRequest request, HttpServletResponse response)
      throws IOException, ServletException {
    String path = request.getRequestURI().replace("/os_recorder/test_steps", "/os_recorder/v2/test_steps");
    log.debug("Forwarding test_steps request from {} to: {}", request.getRequestURI(), path);
    request.getRequestDispatcher(path).forward(request, response);
  }

  /**
   * Forward /os_recorder/elements/** to /os_recorder/ui_identifiers/**
   */
  @RequestMapping(path = "/os_recorder/elements/**", produces = MediaType.APPLICATION_JSON_VALUE)
  public void elementsAlias(HttpServletRequest request, HttpServletResponse response)
      throws IOException, ServletException {
    String path = request.getRequestURI().replace("/os_recorder/elements", "/os_recorder/ui_identifiers");
    log.debug("Forwarding elements request from {} to: {}", request.getRequestURI(), path);
    request.getRequestDispatcher(path).forward(request, response);
  }

  /**
   * Forward /os_recorder/element_screen_name/** to
   * /os_recorder/ui_identifiers_screen_name/**
   */
  @RequestMapping(path = "/os_recorder/element_screen_name/**", produces = MediaType.APPLICATION_JSON_VALUE)
  public void elementScreenNameAlias(HttpServletRequest request, HttpServletResponse response)
      throws IOException, ServletException {
    String path = request.getRequestURI().replace("/os_recorder/element_screen_name",
        "/os_recorder/ui_identifiers_screen_name");
    log.debug("Forwarding element_screen_name request from {} to: {}", request.getRequestURI(), path);
    request.getRequestDispatcher(path).forward(request, response);
  }

  /**
   * Forward /os_recorder/element_filters/** to /os_recorder/ui_identifiers/**
   * with filters
   */
  @RequestMapping(path = "/os_recorder/element_filters/**", produces = MediaType.APPLICATION_JSON_VALUE)
  public void elementFiltersAlias(HttpServletRequest request, HttpServletResponse response)
      throws IOException, ServletException {
    String path = request.getRequestURI().replace("/os_recorder/element_filters", "/os_recorder/ui_identifiers");
    log.debug("Forwarding element_filters request from {} to: {}", request.getRequestURI(), path);
    request.getRequestDispatcher(path).forward(request, response);
  }

  /**
   * Forward /os_recorder/element_tags/** to /os_recorder/ui_identifiers/** with
   * tags
   */
  @RequestMapping(path = "/os_recorder/element_tags/**", produces = MediaType.APPLICATION_JSON_VALUE)
  public void elementTagsAlias(HttpServletRequest request, HttpServletResponse response)
      throws IOException, ServletException {
    String path = request.getRequestURI().replace("/os_recorder/element_tags", "/os_recorder/ui_identifiers");
    log.debug("Forwarding element_tags request from {} to: {}", request.getRequestURI(), path);
    request.getRequestDispatcher(path).forward(request, response);
  }

  /**
   * Forward /os_recorder/sessions to /sessions
   * The extension calls /os_recorder/sessions but the server has /sessions
   */
  @RequestMapping(path = "/os_recorder/sessions", produces = MediaType.APPLICATION_JSON_VALUE)
  public void sessionsAlias(HttpServletRequest request, HttpServletResponse response)
      throws IOException, ServletException {
    String path = "/sessions";
    log.debug("Forwarding sessions request from {} to: {}", request.getRequestURI(), path);
    request.getRequestDispatcher(path).forward(request, response);
  }
}
