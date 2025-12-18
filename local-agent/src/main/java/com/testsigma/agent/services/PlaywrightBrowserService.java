/*
 * Copyright (C) 2024 Testsigma Technologies Inc.
 * All rights reserved.
 */

package com.testsigma.agent.services;

import com.microsoft.playwright.*;
import com.testsigma.automator.entity.TestDeviceEntity;
import com.testsigma.automator.entity.TestDeviceSettings;
import lombok.extern.log4j.Log4j2;
import org.springframework.stereotype.Service;

import javax.annotation.PreDestroy;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Map;

/**
 * Service for launching and managing browser instances using Playwright.
 * This provides a reliable fallback mechanism when Selenium-based browser
 * launching fails. Playwright handles browser binaries and drivers automatically.
 */
@Service
@Log4j2
public class PlaywrightBrowserService {

    private Playwright playwright;
    private final Map<Long, BrowserContext> activeSessions = new ConcurrentHashMap<>();
    private final Map<Long, Page> activePages = new ConcurrentHashMap<>();

    /**
     * Launch a browser for the given test execution.
     * This uses Playwright to reliably launch a browser window.
     *
     * @param testDeviceEntity The test device configuration
     * @return The Playwright Page object for browser interaction
     */
    public Page launchBrowser(TestDeviceEntity testDeviceEntity) {
        log.info("Launching browser using Playwright for environment: {}", testDeviceEntity.getId());

        try {
            // Initialize Playwright if not already done
            if (playwright == null) {
                log.info("Initializing Playwright...");
                playwright = Playwright.create();
                log.info("Playwright initialized successfully");
            }

            TestDeviceSettings settings = testDeviceEntity.getEnvSettings();
            String browserType = settings.getBrowser();
            
            Browser browser = launchBrowserByType(browserType, settings);
            
            // Create a new browser context (like an incognito window)
            BrowserContext context = browser.newContext(new Browser.NewContextOptions()
                .setViewportSize(1920, 1080)
                .setIgnoreHTTPSErrors(true));
            
            // Create a new page
            Page page = context.newPage();
            
            // Store references for cleanup
            Long envResultId = testDeviceEntity.getEnvironmentResultId();
            activeSessions.put(envResultId, context);
            activePages.put(envResultId, page);
            
            log.info("Browser launched successfully with Playwright. Session ID: {}", envResultId);
            
            // Navigate to a blank page to ensure browser is ready
            page.navigate("about:blank");
            
            return page;
            
        } catch (Exception e) {
            log.error("Failed to launch browser with Playwright: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to launch browser: " + e.getMessage(), e);
        }
    }

    /**
     * Launch the appropriate browser based on type.
     */
    private Browser launchBrowserByType(String browserType, TestDeviceSettings settings) {
        BrowserType.LaunchOptions options = new BrowserType.LaunchOptions()
            .setHeadless(false)  // Always visible for test execution
            .setSlowMo(50);      // Slight slowdown for visibility

        log.info("Launching browser type: {}", browserType);

        if (browserType == null || browserType.isEmpty()) {
            browserType = "GoogleChrome";
        }

        switch (browserType.toLowerCase()) {
            case "googlechrome":
            case "chrome":
                return playwright.chromium().launch(options
                    .setChannel("chrome"));  // Use installed Chrome
            case "mozillafirefox":
            case "firefox":
                return playwright.firefox().launch(options);
            case "microsoftedge":
            case "edge":
                return playwright.chromium().launch(options
                    .setChannel("msedge"));  // Use installed Edge
            case "safari":
                return playwright.webkit().launch(options);
            default:
                log.warn("Unknown browser type: {}. Defaulting to Chromium", browserType);
                return playwright.chromium().launch(options);
        }
    }

    /**
     * Navigate to a URL in the browser.
     */
    public void navigateTo(Long envResultId, String url) {
        Page page = activePages.get(envResultId);
        if (page != null) {
            log.info("Navigating to URL: {}", url);
            page.navigate(url);
        } else {
            log.warn("No active page found for environment result: {}", envResultId);
        }
    }

    /**
     * Get the current page for an execution.
     */
    public Page getPage(Long envResultId) {
        return activePages.get(envResultId);
    }

    /**
     * Check if a session is active.
     */
    public boolean hasActiveSession(Long envResultId) {
        return activePages.containsKey(envResultId);
    }

    /**
     * Close a specific browser session.
     */
    public void closeSession(Long envResultId) {
        log.info("Closing browser session for environment result: {}", envResultId);
        
        try {
            Page page = activePages.remove(envResultId);
            if (page != null && !page.isClosed()) {
                page.close();
            }
            
            BrowserContext context = activeSessions.remove(envResultId);
            if (context != null) {
                context.close();
            }
            
            log.info("Browser session closed for environment result: {}", envResultId);
        } catch (Exception e) {
            log.error("Error closing browser session: {}", e.getMessage(), e);
        }
    }

    /**
     * Cleanup all resources on shutdown.
     */
    @PreDestroy
    public void cleanup() {
        log.info("Cleaning up Playwright resources...");
        
        // Close all active sessions
        for (Long envResultId : activeSessions.keySet()) {
            closeSession(envResultId);
        }
        
        // Close Playwright
        if (playwright != null) {
            try {
                playwright.close();
                playwright = null;
                log.info("Playwright closed successfully");
            } catch (Exception e) {
                log.error("Error closing Playwright: {}", e.getMessage(), e);
            }
        }
    }

    /**
     * Install Playwright browsers if needed.
     * Call this on first run or if browsers are not available.
     */
    public void installBrowsers() {
        log.info("Installing Playwright browsers...");
        try {
            // Playwright automatically downloads browsers when needed
            // This method is here for explicit installation if required
            Playwright pw = Playwright.create();
            pw.chromium().launch(new BrowserType.LaunchOptions().setHeadless(true)).close();
            pw.close();
            log.info("Playwright browsers installed successfully");
        } catch (Exception e) {
            log.error("Failed to install Playwright browsers: {}", e.getMessage(), e);
        }
    }
}
