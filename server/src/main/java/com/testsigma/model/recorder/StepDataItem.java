package com.testsigma.model.recorder;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;

import java.io.Serializable;

/**
 * Represents a single test data item in stepDataList.
 * This structure matches what the extension expects for rendering step text.
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public class StepDataItem implements Serializable {

  private Long id;
  private String key;
  private String type;
  private String value;
  private Boolean isEncrypted = false;
  private Long testDataFunctionId;
  private Long mailboxId;
  private Long phoneNumberId;
  private Long variableId;
  private Object testDataFunction;
  private Object testDataKibbutzFunction;

  public StepDataItem() {
  }

  public StepDataItem(String key, String type, String value) {
    this.key = key;
    this.type = type;
    this.value = value;
  }
}
