package com.testsigma.filter;

import lombok.extern.log4j.Log4j2;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import javax.servlet.*;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletRequestWrapper;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/**
 * Filter to rewrite URLs from /os_recorder/private/... to /os_recorder/...
 * This handles the mismatch between the Chrome extension's API paths (which
 * include /private)
 * and the server's recorder endpoints (which don't have /private).
 *
 * Extension calls: /os_recorder/private/test_cases,
 * /os_recorder/private/nlp_templates, etc.
 * Server expects: /os_recorder/test_cases, /os_recorder/v2/nlp_templates, etc.
 */
@Log4j2
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 1)
public class RecorderUrlRewriteFilter implements Filter {

  private static final String OS_RECORDER_PRIVATE_PREFIX = "/os_recorder/private/";
  private static final String OS_RECORDER_PREFIX = "/os_recorder/";

  // Mapping of extension paths to server paths (paths that need special handling)
  private static final Map<String, String> PATH_MAPPINGS = new HashMap<>();

  static {
    // These endpoints use /v2/ on the server side
    PATH_MAPPINGS.put("nlp_templates", "v2/nlp_templates");
    PATH_MAPPINGS.put("test_steps", "v2/test_steps");

    // These endpoints have different names
    PATH_MAPPINGS.put("elements", "ui_identifiers");
    PATH_MAPPINGS.put("element_screen_name", "ui_identifiers_screen_name");
    PATH_MAPPINGS.put("element_filters", "ui_identifier_filters");
    PATH_MAPPINGS.put("element_tags", "ui_identifier_tags");
  }

  @Override
  public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
      throws IOException, ServletException {

    HttpServletRequest httpRequest = (HttpServletRequest) request;
    String requestURI = httpRequest.getRequestURI();

    // Check if the request is for /os_recorder/private/...
    if (requestURI != null && requestURI.startsWith(OS_RECORDER_PRIVATE_PREFIX)) {
      String pathAfterPrivate = requestURI.substring(OS_RECORDER_PRIVATE_PREFIX.length());
      String newPath = rewritePath(pathAfterPrivate);
      String newURI = OS_RECORDER_PREFIX + newPath;

      log.debug("Rewriting recorder URL from {} to {}", requestURI, newURI);

      // Forward to the rewritten URL
      request.getRequestDispatcher(newURI).forward(httpRequest, response);
      return;
    }

    // Also handle /os_recorder/ paths that need rewriting (without /private)
    if (requestURI != null && requestURI.startsWith(OS_RECORDER_PREFIX)
        && !requestURI.startsWith(OS_RECORDER_PRIVATE_PREFIX)) {
      String pathAfterOsRecorder = requestURI.substring(OS_RECORDER_PREFIX.length());
      String newPath = rewritePath(pathAfterOsRecorder);

      // Only forward if path was actually rewritten
      if (!newPath.equals(pathAfterOsRecorder)) {
        String newURI = OS_RECORDER_PREFIX + newPath;
        log.debug("Rewriting recorder URL from {} to {}", requestURI, newURI);
        request.getRequestDispatcher(newURI).forward(httpRequest, response);
        return;
      }
    }

    chain.doFilter(request, response);
  }

  /**
   * Rewrite the path based on known mappings
   */
  private String rewritePath(String path) {
    // Check each mapping
    for (Map.Entry<String, String> entry : PATH_MAPPINGS.entrySet()) {
      String oldPath = entry.getKey();
      String newPath = entry.getValue();

      if (path.equals(oldPath) || path.startsWith(oldPath + "/") || path.startsWith(oldPath + "?")) {
        // Replace the path prefix
        return newPath + path.substring(oldPath.length());
      }
    }

    // No special mapping, just return the path as-is (removes /private/)
    return path;
  }

  @Override
  public void init(FilterConfig filterConfig) throws ServletException {
    log.info(
        "RecorderUrlRewriteFilter initialized - will rewrite /os_recorder/private/* to /os_recorder/* with path mappings");
  }

  @Override
  public void destroy() {
    // Cleanup if needed
  }
}
