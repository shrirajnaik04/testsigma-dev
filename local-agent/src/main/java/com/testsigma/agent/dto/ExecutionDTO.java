/*
 * Copyright (C) 2024 Testsigma Technologies Inc.
 * All rights reserved.
 */

package com.testsigma.agent.dto;

import com.testsigma.automator.entity.TestDeviceEntity;
import lombok.Data;

/**
 * DTO for execution information received from the local server.
 */
@Data
public class ExecutionDTO {

  /**
   * The test device/environment entity for execution
   */
  private TestDeviceEntity environment;
}
