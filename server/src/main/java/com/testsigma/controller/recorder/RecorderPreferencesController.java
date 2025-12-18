package com.testsigma.controller.recorder;

import com.testsigma.dto.UserPreferenceDTO;
import com.testsigma.exception.ResourceNotFoundException;
import com.testsigma.mapper.UserPreferenceMapper;
import com.testsigma.model.WorkspaceVersion;
import com.testsigma.model.UserPreference;
import com.testsigma.service.WorkspaceVersionService;
import com.testsigma.service.CurrentUserService;
import com.testsigma.service.UserPreferenceService;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * Controller for handling recorder preferences requests from the Chrome
 * extension.
 * The extension calls
 * /os_recorder/recorder_preferences/{versionId}/{applicationType}
 */
@RestController
@RequestMapping(path = "/os_recorder/recorder_preferences", produces = MediaType.APPLICATION_JSON_VALUE)
@Log4j2
@RequiredArgsConstructor(onConstructor = @__({ @Autowired }))
public class RecorderPreferencesController {

  private final UserPreferenceService userPreferenceService;
  private final UserPreferenceMapper userPreferenceMapper;
  private final WorkspaceVersionService workspaceVersionService;

  /**
   * Get recorder preferences for a specific version and application type.
   * The extension calls this endpoint when the recorder widget is loaded.
   */
  @GetMapping("/{versionId}/{applicationType}")
  public Map<String, Object> getRecorderPreferences(
      @PathVariable("versionId") Long versionId,
      @PathVariable("applicationType") String applicationType) throws ResourceNotFoundException {
    log.debug("GET /os_recorder/recorder_preferences/{}/{}", versionId, applicationType);

    Map<String, Object> preferences = new HashMap<>();

    try {
      // Get workspace version info
      WorkspaceVersion workspaceVersion = workspaceVersionService.find(versionId);

      // Return preferences structure expected by the extension
      preferences.put("versionId", versionId);
      preferences.put("applicationType", applicationType);
      preferences.put("workspaceId", workspaceVersion.getWorkspaceId());
      preferences.put("workspaceName",
          workspaceVersion.getWorkspace() != null ? workspaceVersion.getWorkspace().getName() : "");
      preferences.put("versionName", workspaceVersion.getVersionName());

      // Recorder-specific settings
      preferences.put("recordingEnabled", true);
      preferences.put("captureScreenshots", true);
      preferences.put("highlightElements", true);

      log.debug("Returning recorder preferences: {}", preferences);
    } catch (ResourceNotFoundException e) {
      log.warn("Version {} not found, returning default preferences", versionId);
      preferences.put("versionId", versionId);
      preferences.put("applicationType", applicationType);
      preferences.put("recordingEnabled", true);
    }

    return preferences;
  }

  /**
   * Get recorder preferences (without version/applicationType in path).
   */
  @GetMapping
  public Map<String, Object> getDefaultRecorderPreferences() {
    log.debug("GET /os_recorder/recorder_preferences (default)");

    Map<String, Object> preferences = new HashMap<>();
    preferences.put("recordingEnabled", true);
    preferences.put("captureScreenshots", true);
    preferences.put("highlightElements", true);

    return preferences;
  }
}
