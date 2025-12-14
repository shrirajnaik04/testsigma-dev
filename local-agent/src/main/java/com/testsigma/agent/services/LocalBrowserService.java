/*
 * Copyright (C) 2024 Testsigma Technologies Inc.
 * All rights reserved.
 */

package com.testsigma.agent.services;

import com.testsigma.agent.dto.AgentBrowser;
import lombok.extern.log4j.Log4j2;
import org.apache.commons.lang3.SystemUtils;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.util.HashSet;
import java.util.Set;

/**
 * Service for detecting and managing browsers installed on the local system.
 */
@Log4j2
@Service
public class LocalBrowserService {

  private Set<AgentBrowser> browserList = new HashSet<>();

  @PostConstruct
  public void initialize() {
    log.info("Detecting installed browsers...");
    try {
      if (SystemUtils.IS_OS_WINDOWS) {
        detectWindowsBrowsers();
      } else if (SystemUtils.IS_OS_MAC) {
        detectMacBrowsers();
      } else if (SystemUtils.IS_OS_LINUX) {
        detectLinuxBrowsers();
      }
      log.info("Detected {} browser(s)", browserList.size());
      browserList.forEach(b -> log.info("  - {} v{}", b.getName(), b.getVersion()));
    } catch (Exception e) {
      log.error("Error detecting browsers: {}", e.getMessage(), e);
    }
  }

  public Set<AgentBrowser> getBrowserList() {
    return browserList;
  }

  private void detectWindowsBrowsers() {
    // Detect Chrome
    detectChrome();
    // Detect Firefox
    detectFirefox();
    // Detect Edge
    detectEdge();
  }

  private void detectMacBrowsers() {
    // Detect Chrome on Mac
    String chromePath = "/Applications/Google Chrome.app/Contents/MacOS/Google Chrome";
    if (new File(chromePath).exists()) {
      String version = getMacAppVersion("/Applications/Google Chrome.app");
      browserList.add(new AgentBrowser("Chrome", "GoogleChrome", version, 64));
    }

    // Detect Firefox on Mac
    String firefoxPath = "/Applications/Firefox.app/Contents/MacOS/firefox";
    if (new File(firefoxPath).exists()) {
      String version = getMacAppVersion("/Applications/Firefox.app");
      browserList.add(new AgentBrowser("Firefox", "MozillaFirefox", version, 64));
    }

    // Detect Safari on Mac
    String safariPath = "/Applications/Safari.app/Contents/MacOS/Safari";
    if (new File(safariPath).exists()) {
      String version = getMacAppVersion("/Applications/Safari.app");
      browserList.add(new AgentBrowser("Safari", "Safari", version, 64));
    }

    // Detect Edge on Mac
    String edgePath = "/Applications/Microsoft Edge.app/Contents/MacOS/Microsoft Edge";
    if (new File(edgePath).exists()) {
      String version = getMacAppVersion("/Applications/Microsoft Edge.app");
      browserList.add(new AgentBrowser("Edge", "MicrosoftEdge", version, 64));
    }
  }

  private void detectLinuxBrowsers() {
    // Detect Chrome on Linux
    String chromeVersion = executeCommand("google-chrome --version");
    if (chromeVersion != null && chromeVersion.contains("Google Chrome")) {
      String version = extractVersion(chromeVersion);
      browserList.add(new AgentBrowser("Chrome", "GoogleChrome", version, 64));
    }

    // Detect Chromium on Linux
    String chromiumVersion = executeCommand("chromium-browser --version");
    if (chromiumVersion != null && chromiumVersion.contains("Chromium")) {
      String version = extractVersion(chromiumVersion);
      browserList.add(new AgentBrowser("Chrome", "Chromium", version, 64));
    }

    // Detect Firefox on Linux
    String firefoxVersion = executeCommand("firefox --version");
    if (firefoxVersion != null && firefoxVersion.contains("Mozilla Firefox")) {
      String version = extractVersion(firefoxVersion);
      browserList.add(new AgentBrowser("Firefox", "MozillaFirefox", version, 64));
    }
  }

  private void detectChrome() {
    String[] chromePaths = {
        System.getenv("ProgramFiles") + "\\Google\\Chrome\\Application\\chrome.exe",
        System.getenv("ProgramFiles(x86)") + "\\Google\\Chrome\\Application\\chrome.exe",
        System.getenv("LOCALAPPDATA") + "\\Google\\Chrome\\Application\\chrome.exe"
    };

    for (String path : chromePaths) {
      if (path != null && new File(path).exists()) {
        String version = getWindowsChromeVersion(path);
        browserList.add(new AgentBrowser("Chrome", "GoogleChrome", version, 64));
        break;
      }
    }
  }

  private void detectFirefox() {
    String[] firefoxPaths = {
        System.getenv("ProgramFiles") + "\\Mozilla Firefox\\firefox.exe",
        System.getenv("ProgramFiles(x86)") + "\\Mozilla Firefox\\firefox.exe"
    };

    for (String path : firefoxPaths) {
      if (path != null && new File(path).exists()) {
        String version = getWindowsFirefoxVersion(path);
        browserList.add(new AgentBrowser("Firefox", "MozillaFirefox", version, 64));
        break;
      }
    }
  }

  private void detectEdge() {
    String[] edgePaths = {
        System.getenv("ProgramFiles") + "\\Microsoft\\Edge\\Application\\msedge.exe",
        System.getenv("ProgramFiles(x86)") + "\\Microsoft\\Edge\\Application\\msedge.exe"
    };

    for (String path : edgePaths) {
      if (path != null && new File(path).exists()) {
        String version = getWindowsEdgeVersion(path);
        browserList.add(new AgentBrowser("Edge", "MicrosoftEdge", version, 64));
        break;
      }
    }
  }

  private String getWindowsChromeVersion(String chromePath) {
    try {
      File chromeDir = new File(chromePath).getParentFile();
      File[] versionDirs = chromeDir.listFiles((dir, name) -> name.matches("\\d+\\..*"));
      if (versionDirs != null && versionDirs.length > 0) {
        return versionDirs[0].getName().split("\\.")[0];
      }
    } catch (Exception e) {
      log.debug("Could not get Chrome version: {}", e.getMessage());
    }
    return "unknown";
  }

  private String getWindowsFirefoxVersion(String firefoxPath) {
    String output = executeCommand("\"" + firefoxPath + "\" --version | more");
    if (output != null && output.contains("Mozilla Firefox")) {
      return extractVersion(output);
    }
    return "unknown";
  }

  private String getWindowsEdgeVersion(String edgePath) {
    try {
      File edgeDir = new File(edgePath).getParentFile();
      File[] versionDirs = edgeDir.listFiles((dir, name) -> name.matches("\\d+\\..*"));
      if (versionDirs != null && versionDirs.length > 0) {
        return versionDirs[0].getName().split("\\.")[0];
      }
    } catch (Exception e) {
      log.debug("Could not get Edge version: {}", e.getMessage());
    }
    return "unknown";
  }

  private String getMacAppVersion(String appPath) {
    String output = executeCommand("defaults read \"" + appPath + "/Contents/Info\" CFBundleShortVersionString");
    return output != null ? output.trim() : "unknown";
  }

  private String extractVersion(String versionString) {
    if (versionString == null)
      return "unknown";
    String[] parts = versionString.split(" ");
    for (String part : parts) {
      if (part.matches("\\d+(\\.\\d+)*")) {
        return part.split("\\.")[0]; // Return major version
      }
    }
    return "unknown";
  }

  private String executeCommand(String command) {
    try {
      ProcessBuilder pb;
      if (SystemUtils.IS_OS_WINDOWS) {
        pb = new ProcessBuilder("cmd", "/c", command);
      } else {
        pb = new ProcessBuilder("sh", "-c", command);
      }
      pb.redirectErrorStream(true);
      Process process = pb.start();

      StringBuilder output = new StringBuilder();
      try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
        String line;
        while ((line = reader.readLine()) != null) {
          output.append(line);
        }
      }
      process.waitFor();
      return output.toString();
    } catch (Exception e) {
      log.debug("Command execution failed: {}", e.getMessage());
      return null;
    }
  }
}
