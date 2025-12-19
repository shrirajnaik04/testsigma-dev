package com.testsigma.model.recorder;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

/**
 * DTO representing an element associated with a test step.
 * Used to pass element information to the recorder widget for display.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class TestStepElementDTO {

  /**
   * The element ID
   */
  private Long elementId;

  /**
   * The element name to display
   */
  private String name;

  /**
   * Alternative element name field (for compatibility)
   */
  private String elementName;

  /**
   * The type of element reference: "UIElement", "FromUIElement", "ToUIElement"
   */
  private String elementType;

  /**
   * Constructor with essential fields
   */
  public TestStepElementDTO(Long elementId, String name, String elementType) {
    this.elementId = elementId;
    this.name = name;
    this.elementName = name;
    this.elementType = elementType;
  }
}
